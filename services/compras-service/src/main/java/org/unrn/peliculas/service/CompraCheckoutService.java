package org.unrn.peliculas.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.integration.CartCheckoutDTO;
import org.unrn.peliculas.integration.CatalogoMovieDTO;
import org.unrn.peliculas.integration.ComprasServiceClients;
import org.unrn.peliculas.integration.DiscountDTO;
import org.unrn.peliculas.integration.ReservationRequest;
import org.unrn.peliculas.integration.ReservationResponse;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CheckoutState;
import org.unrn.peliculas.model.CustomerSnapshot;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.model.PurchaseItemSnapshot;
import org.unrn.peliculas.model.ReservationState;
import org.unrn.peliculas.repository.CheckoutAttemptRepository;
import org.unrn.peliculas.repository.PurchaseRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CompraCheckoutService {

    private static final Logger logger = LoggerFactory.getLogger(CompraCheckoutService.class);
    private final CheckoutAttemptRepository attemptRepository;
    private final PurchaseRepository purchaseRepository;
    private final ComprasServiceClients serviceClients;
    private final PurchasePersistenceService persistenceService;
    private final CompraResponseMapper responseMapper;
    private final String currency;

    public CompraCheckoutService(
            CheckoutAttemptRepository attemptRepository,
            PurchaseRepository purchaseRepository,
            ComprasServiceClients serviceClients,
            PurchasePersistenceService persistenceService,
            CompraResponseMapper responseMapper,
            @Value("${app.events.currency:ARS}") String currency) {
        this.attemptRepository = attemptRepository;
        this.purchaseRepository = purchaseRepository;
        this.serviceClients = serviceClients;
        this.persistenceService = persistenceService;
        this.responseMapper = responseMapper;
        this.currency = currency;
    }

    public CheckoutResult checkout(Jwt jwt, String rawIdempotencyKey) {
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El token no contiene sub.");
        }
        claimObligatorio(jwt, "email");
        claimObligatorio(jwt, "given_name");
        claimObligatorio(jwt, "family_name");
        String idempotencyKey = validateIdempotencyKey(rawIdempotencyKey);
        CheckoutAttempt attempt = findOrCreateAttempt(subject, idempotencyKey);

        if (attempt.state() == CheckoutState.CONFIRMED) {
            PurchaseDocument purchase = purchaseRepository.findByCheckoutId(attempt.checkoutId())
                    .orElseThrow(() -> new IllegalStateException("Compra confirmada sin documento persistido."));
            vaciarCarritoIdempotentemente(attempt);
            return new CheckoutResult(responseMapper.from(purchase), true);
        }
        if (attempt.state() == CheckoutState.FAILED || attempt.state() == CheckoutState.EXPIRED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    attempt.failureReason() == null ? "El checkout ya terminó." : attempt.failureReason());
        }

        if (attempt.state() == CheckoutState.RECEIVED) {
            prepareFromAuthoritativeData(attempt, jwt);
            attempt = attemptRepository.save(attempt);
        }

        if (attempt.state() == CheckoutState.PREPARED) {
            ReservationResponse reservation = requestOrRecoverReservation(attempt);
            if (reservation == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "No se pudo confirmar el resultado de la reserva; el checkout quedó pendiente.");
            }
            if (reservation.estado() == ReservationState.RELEASED
                    || reservation.estado() == ReservationState.EXPIRED) {
                persistenceService.markFailed(attempt, "La reserva de stock ya no está activa.",
                        reservation.estado() == ReservationState.EXPIRED);
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La reserva de stock ya no está activa.");
            }
            try {
                persistenceService.persistPending(attempt);
            } catch (RuntimeException persistenceFailure) {
                compensateIfSafe(attempt);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "No se pudo guardar la compra; se solicitó liberar la reserva si seguía activa.",
                        persistenceFailure);
            }
            attempt = attemptRepository.findById(attempt.checkoutId()).orElseThrow();
        }

        return confirmarYFinalizar(attempt);
    }

    public CheckoutAttempt ownedAttempt(String checkoutId, String subject) {
        return attemptRepository.findById(checkoutId)
                .filter(attempt -> attempt.subject().equals(subject))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la compra."));
    }

    private CheckoutResult confirmarYFinalizar(CheckoutAttempt attempt) {
        ReservationResponse status = consultarReserva(attempt.checkoutId());
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar el estado de la reserva; el checkout permanece pendiente.");
        }
        if (status.estado() == ReservationState.ACTIVE) {
            try {
                status = serviceClients.confirmarReserva(attempt.checkoutId());
            } catch (RestClientException ambiguousFailure) {
                logger.warn("Respuesta ambigua al confirmar stock para checkout {}", attempt.checkoutId(),
                        ambiguousFailure);
                status = consultarReserva(attempt.checkoutId());
            }
        }
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo resolver el resultado de la confirmación; no se liberó la reserva.");
        }
        if (status.estado() == ReservationState.CONFIRMED) {
            PurchaseDocument purchase = persistenceService.confirmAndWriteOutbox(attempt);
            CheckoutAttempt refreshed = attemptRepository.findById(attempt.checkoutId()).orElse(attempt);
            vaciarCarritoIdempotentemente(refreshed);
            return new CheckoutResult(responseMapper.from(purchase), true);
        }
        if (status.estado() == ReservationState.EXPIRED || status.estado() == ReservationState.RELEASED) {
            persistenceService.markFailed(attempt, "La reserva expiró o fue liberada antes de confirmarse.",
                    status.estado() == ReservationState.EXPIRED);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La reserva expiró o fue liberada; la compra no fue confirmada.");
        }
        return new CheckoutResult(responseMapper.pending(attempt), false);
    }

    private ReservationResponse requestOrRecoverReservation(CheckoutAttempt attempt) {
        ReservationRequest request = new ReservationRequest(
                attempt.checkoutId(),
                attempt.items().stream()
                        .map(item -> new ReservationRequest.Item(item.peliculaId(), item.cantidad()))
                        .toList());
        try {
            return serviceClients.reservar(request);
        } catch (RestClientResponseException responseFailure) {
            if (responseFailure.getStatusCode().is4xxClientError()) {
                persistenceService.markFailed(attempt, "Catálogo rechazó la reserva de stock.", false);
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Catálogo rechazó la reserva de stock.", responseFailure);
            }
        } catch (RestClientException ambiguousFailure) {
            logger.warn("Resultado ambiguo al reservar stock para checkout {}", attempt.checkoutId(),
                    ambiguousFailure);
        }
        return consultarReserva(attempt.checkoutId());
    }

    private ReservationResponse consultarReserva(String checkoutId) {
        try {
            return serviceClients.consultarReserva(checkoutId).orElse(null);
        } catch (RestClientException exception) {
            logger.warn("No se pudo consultar la reserva de stock para checkout {}", checkoutId, exception);
            return null;
        }
    }

    private void compensateIfSafe(CheckoutAttempt attempt) {
        try {
            if (purchaseRepository.findByCheckoutId(attempt.checkoutId()).isPresent()) {
                return;
            }
            ReservationResponse state = serviceClients.consultarReserva(attempt.checkoutId()).orElse(null);
            if (state != null && state.estado() == ReservationState.ACTIVE) {
                serviceClients.liberarReserva(attempt.checkoutId());
                persistenceService.markFailed(attempt, "No se pudo persistir la compra intermedia.", false);
            }
        } catch (RuntimeException compensationFailure) {
            logger.error("No se pudo resolver/liberar la reserva del checkout {}; se reconciliará al reintentar",
                    attempt.checkoutId(), compensationFailure);
        }
    }

    private void prepareFromAuthoritativeData(CheckoutAttempt attempt, Jwt jwt) {
        CartCheckoutDTO cart;
        try {
            cart = serviceClients.obtenerCarritoCheckout();
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar el carrito.", exception);
        }
        if (cart == null || cart.items() == null || cart.items().isEmpty()) {
            persistenceService.markFailed(attempt, "El carrito está vacío.", false);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El carrito está vacío.");
        }
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (CartCheckoutDTO.ItemDTO cartItem : cart.items()) {
            if (cartItem == null || cartItem.pelicula() == null
                    || cartItem.pelicula().idPelicula() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Carrito devolvió un ítem sin película identificada.");
            }
            quantities.merge(cartItem.pelicula().idPelicula(), 1, Math::addExact);
        }

        Map<Long, CatalogoMovieDTO> movies = new LinkedHashMap<>();
        for (var entry : quantities.entrySet()) {
            CatalogoMovieDTO movie;
            try {
                movie = serviceClients.obtenerPelicula(entry.getKey());
            } catch (RestClientException exception) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "No se pudo validar la película " + entry.getKey() + " en Catálogo.", exception);
            }
            if (movie == null || movie.idPelicula() == null || !movie.idPelicula().equals(entry.getKey())
                    || movie.stock() < entry.getValue()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La película no está disponible en la cantidad solicitada: " + entry.getKey());
            }
            long basePriceMinor = minor(movie.precio());
            if (basePriceMinor <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Catálogo devolvió un precio inválido para la película " + entry.getKey());
            }
            movies.put(entry.getKey(), movie);
        }

        List<DiscountDTO> activeDiscounts;
        try {
            activeDiscounts = serviceClients.obtenerDescuentosVigentes(quantities.keySet());
        } catch (RestClientResponseException responseFailure) {
            if (responseFailure.getStatusCode().is4xxClientError()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Descuentos rechazó la consulta de descuentos vigentes.", responseFailure);
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudieron consultar los descuentos vigentes.", responseFailure);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudieron consultar los descuentos vigentes.", exception);
        }
        if (activeDiscounts == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Descuentos devolvió una respuesta vacía.");
        }
        Map<Long, DiscountDTO> discountsByMovie = new LinkedHashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (DiscountDTO discount : activeDiscounts) {
            if (!esDescuentoAplicable(discount, quantities, now)) {
                continue;
            }
            if (discountsByMovie.putIfAbsent(discount.peliculaId(), discount) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Descuentos devolvió una respuesta ambigua o inconsistente.");
            }
        }

        List<PurchaseItemSnapshot> snapshots = new ArrayList<>();
        long subtotalMinor = 0;
        long discountMinor = 0;
        for (var entry : quantities.entrySet()) {
            CatalogoMovieDTO movie = movies.get(entry.getKey());
            long basePriceMinor = minor(movie.precio());
            DiscountDTO discount = discountsByMovie.get(entry.getKey());
            long unitDiscountMinor = discount == null
                    ? 0
                    : calcularDescuentoMinor(basePriceMinor, discount.porcentaje());
            unitDiscountMinor = Math.min(unitDiscountMinor, basePriceMinor);
            long finalUnitPriceMinor = basePriceMinor - unitDiscountMinor;
            if (finalUnitPriceMinor < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Se obtuvo un importe inválido para la película " + entry.getKey());
            }
            int quantity = entry.getValue();
            long lineSubtotal = Math.multiplyExact(basePriceMinor, quantity);
            long lineDiscountMinor = discount == null
                    ? 0
                    : Math.min(calcularDescuentoMinor(lineSubtotal, discount.porcentaje()), lineSubtotal);
            long lineTotal = Math.subtractExact(lineSubtotal, lineDiscountMinor);
            subtotalMinor = Math.addExact(subtotalMinor, lineSubtotal);
            discountMinor = Math.addExact(discountMinor, lineDiscountMinor);
            snapshots.add(snapshot(movie, quantity, finalUnitPriceMinor, unitDiscountMinor,
                    lineSubtotal, lineDiscountMinor));
        }
        long totalMinor = Math.subtractExact(subtotalMinor, discountMinor);
        CustomerSnapshot customer = new CustomerSnapshot(
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("email"));
        attempt.prepare(customer, snapshots, subtotalMinor, discountMinor, totalMinor, currency, Instant.now());
    }

    private static boolean esDescuentoAplicable(
            DiscountDTO discount, Map<Long, Integer> quantities, LocalDateTime now) {
        return discount != null
                && discount.publicado()
                && discount.peliculaId() != null
                && discount.peliculaId() > 0
                && quantities.containsKey(discount.peliculaId())
                && discount.fechaInicio() != null
                && discount.fechaFin() != null
                && discount.fechaFin().isAfter(discount.fechaInicio())
                && !now.isBefore(discount.fechaInicio())
                && !now.isAfter(discount.fechaFin())
                && discount.porcentaje() != null
                && discount.porcentaje().signum() > 0
                && discount.porcentaje().compareTo(new BigDecimal("100")) <= 0;
    }

    private static long calcularDescuentoMinor(long precioMinor, BigDecimal porcentaje) {
        try {
            return BigDecimal.valueOf(precioMinor)
                    .multiply(porcentaje)
                    .divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP)
                    .longValueExact();
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Descuentos devolvió un porcentaje no válido.", exception);
        }
    }

    private static PurchaseItemSnapshot snapshot(
            CatalogoMovieDTO movie,
            int quantity,
            long finalUnitPriceMinor,
            long discountUnitMinor,
            long lineSubtotalMinor,
            long lineDiscountMinor) {
        return new PurchaseItemSnapshot(
                UUID.randomUUID().toString(),
                movie.idPelicula(),
                movie.titulo(),
                movie.fechaSalida(),
                movie.actores() == null ? List.of() : movie.actores().stream()
                        .map(CatalogoMovieDTO.ActorDTO::actor).toList(),
                movie.directores() == null ? List.of() : movie.directores().stream()
                        .map(CatalogoMovieDTO.DirectorDTO::director).toList(),
                movie.formato(),
                movie.genero(),
                movie.sinopsis(),
                movie.condicion(),
                movie.imagenChica(),
                movie.imagenGrande(),
                movie.stock(),
                quantity,
                finalUnitPriceMinor,
                discountUnitMinor,
                lineSubtotalMinor,
                lineDiscountMinor);
    }

    private CheckoutAttempt findOrCreateAttempt(String subject, String idempotencyKey) {
        return attemptRepository.findBySubjectAndIdempotencyKey(subject, idempotencyKey)
                .orElseGet(() -> {
                    CheckoutAttempt attempt = new CheckoutAttempt(
                            UUID.randomUUID().toString(), subject, idempotencyKey, Instant.now());
                    try {
                        return attemptRepository.save(attempt);
                    } catch (DuplicateKeyException duplicate) {
                        return attemptRepository.findBySubjectAndIdempotencyKey(subject, idempotencyKey)
                                .orElseThrow(() -> duplicate);
                    }
                });
    }

    private void vaciarCarritoIdempotentemente(CheckoutAttempt attempt) {
        if (attempt.isCartCleared()) {
            return;
        }
        try {
            serviceClients.vaciarCarrito();
            persistenceService.markCartCleared(attempt);
        } catch (RuntimeException exception) {
            logger.warn("Compra {} confirmada, pero no se pudo vaciar el carrito; se reintentará",
                    attempt.checkoutId(), exception);
        }
    }

    private static String validateIdempotencyKey(String key) {
        if (key == null || key.isBlank() || key.length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El header Idempotency-Key es obligatorio y no debe superar 200 caracteres.");
        }
        return key.trim();
    }

    private static String claimObligatorio(Jwt jwt, String claimName) {
        String value = jwt.getClaimAsString(claimName);
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El token no contiene el dato de perfil requerido: " + claimName);
        }
        return value;
    }

    private static long minor(Double amount) {
        if (amount == null || !Double.isFinite(amount)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Catálogo devolvió un importe no válido.");
        }
        return minor(BigDecimal.valueOf(amount));
    }

    private static long minor(BigDecimal amount) {
        if (amount == null || amount.signum() < 0 || amount.scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Descuentos devolvió un importe no válido.");
        }
        try {
            return amount.movePointRight(2)
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "El importe excede el rango admitido.", exception);
        }
    }

    public record CheckoutResult(org.unrn.peliculas.model.CompraResponse purchase, boolean confirmed) {
    }
}
