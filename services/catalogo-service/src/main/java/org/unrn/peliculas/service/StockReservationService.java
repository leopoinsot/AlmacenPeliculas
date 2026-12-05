package org.unrn.peliculas.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.dto.StockReservationRequest;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.model.entity.StockReservation;
import org.unrn.peliculas.model.entity.StockReservation.ReservationStatus;
import org.unrn.peliculas.model.entity.StockReservationLine;
import org.unrn.peliculas.repository.PeliculaRepository;
import org.unrn.peliculas.repository.StockReservationRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StockReservationService {

    private static final String STOCK_RESERVA = "RESERVA";
    private static final String STOCK_RESERVA_CONFIRMADA = "RESERVA_CONFIRMADA";
    private static final String STOCK_RESERVA_LIBERADA = "RESERVA_LIBERADA";

    private final StockReservationRepository reservationRepository;
    private final PeliculaRepository peliculaRepository;
    private final CatalogoEventService eventService;
    private final Duration reservationTtl;

    public StockReservationService(
            StockReservationRepository reservationRepository,
            PeliculaRepository peliculaRepository,
            CatalogoEventService eventService,
            @Value("${app.stock.reservations.ttl:PT15M}") Duration reservationTtl) {
        if (reservationTtl.isZero() || reservationTtl.isNegative()) {
            throw new IllegalArgumentException("El TTL de reservas debe ser positivo.");
        }
        this.reservationRepository = reservationRepository;
        this.peliculaRepository = peliculaRepository;
        this.eventService = eventService;
        this.reservationTtl = reservationTtl;
    }

    @Transactional
    public StockReservation reservar(StockReservationRequest request) {
        Map<Long, Integer> quantities = validarYNormalizar(request);
        Instant now = Instant.now();
        StockReservation existing = reservationRepository.findLockedByCheckoutId(request.checkoutId())
                .orElse(null);
        if (existing != null) {
            expirarSiCorresponde(existing, now);
            if (!cantidades(existing.items()).equals(quantities)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El checkoutId ya fue utilizado con otro conjunto de unidades.");
            }
            return existing;
        }

        Map<Long, Pelicula> movies = bloquearPeliculas(quantities.keySet());
        existing = reservationRepository.findLockedByCheckoutId(request.checkoutId()).orElse(null);
        if (existing != null) {
            expirarSiCorresponde(existing, Instant.now());
            if (!cantidades(existing.items()).equals(quantities)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El checkoutId ya fue utilizado con otro conjunto de unidades.");
            }
            return existing;
        }
        quantities.forEach((peliculaId, quantity) -> {
            Pelicula pelicula = movies.get(peliculaId);
            if (pelicula == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe película con id " + peliculaId);
            }
            if (!pelicula.tieneStockSuficiente(quantity)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No hay suficiente stock para la película: " + pelicula.toDTO().titulo());
            }
        });
        quantities.forEach((peliculaId, quantity) -> {
            Pelicula pelicula = movies.get(peliculaId);
            pelicula.reducirStock(quantity);
            eventService.registrarStock(pelicula, STOCK_RESERVA);
        });

        List<StockReservationLine> lines = quantities.entrySet().stream()
                .map(entry -> new StockReservationLine(entry.getKey(), entry.getValue()))
                .toList();
        return reservationRepository.save(new StockReservation(
                request.checkoutId(), lines, now, now.plus(reservationTtl)));
    }

    @Transactional
    public StockReservation confirmar(String checkoutId) {
        StockReservation reservation = buscarBloqueada(checkoutId);
        expirarSiCorresponde(reservation, Instant.now());
        if (reservation.status() == ReservationStatus.CONFIRMED) {
            return reservation;
        }
        if (reservation.status() != ReservationStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La reserva ya no está activa: " + reservation.status());
        }
        reservation.confirmar(Instant.now());
        Map<Long, Pelicula> movies = bloquearPeliculas(ids(reservation.items()));
        reservation.items().forEach(item -> {
            Pelicula pelicula = movies.get(item.peliculaId());
            if (pelicula != null) {
                eventService.registrarStock(pelicula, STOCK_RESERVA_CONFIRMADA);
            }
        });
        return reservation;
    }

    @Transactional
    public StockReservation liberar(String checkoutId) {
        StockReservation reservation = buscarBloqueada(checkoutId);
        expirarSiCorresponde(reservation, Instant.now());
        if (reservation.status() == ReservationStatus.RELEASED
                || reservation.status() == ReservationStatus.EXPIRED) {
            return reservation;
        }
        if (reservation.status() == ReservationStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede liberar una reserva confirmada.");
        }
        liberarUnidades(reservation, ReservationStatus.RELEASED, Instant.now());
        return reservation;
    }

    @Transactional
    public StockReservation consultar(String checkoutId) {
        StockReservation reservation = buscarBloqueada(checkoutId);
        expirarSiCorresponde(reservation, Instant.now());
        return reservation;
    }

    @Transactional
    public void expirarVencidas() {
        for (String checkoutId : reservationRepository.findExpiredCheckoutIds(Instant.now())) {
            StockReservation reservation = reservationRepository.findLockedByCheckoutId(checkoutId).orElse(null);
            if (reservation != null) {
                expirarSiCorresponde(reservation, Instant.now());
            }
        }
    }

    private void expirarSiCorresponde(StockReservation reservation, Instant now) {
        if (reservation.status() == ReservationStatus.ACTIVE && !reservation.expiresAt().isAfter(now)) {
            liberarUnidades(reservation, ReservationStatus.EXPIRED, now);
        }
    }

    private void liberarUnidades(
            StockReservation reservation,
            ReservationStatus terminalStatus,
            Instant now) {
        Map<Long, Pelicula> movies = bloquearPeliculas(ids(reservation.items()));
        reservation.items().forEach(item -> {
            Pelicula pelicula = movies.get(item.peliculaId());
            if (pelicula == null) {
                throw new IllegalStateException(
                        "No se puede liberar stock: no existe la película " + item.peliculaId());
            }
            pelicula.reponerStock(item.cantidad());
            eventService.registrarStock(pelicula, STOCK_RESERVA_LIBERADA);
        });
        reservation.liberar(terminalStatus, now);
    }

    private StockReservation buscarBloqueada(String checkoutId) {
        return reservationRepository.findLockedByCheckoutId(checkoutId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe reserva para checkoutId " + checkoutId));
    }

    private Map<Long, Pelicula> bloquearPeliculas(Collection<Long> ids) {
        return peliculaRepository.findAllByIdForUpdate(ids.stream().sorted().toList()).stream()
                .collect(Collectors.toMap(pelicula -> pelicula.toDTO().idPelicula(), Function.identity()));
    }

    private static List<Long> ids(List<StockReservationLine> items) {
        return items.stream().map(StockReservationLine::peliculaId).sorted().toList();
    }

    private static Map<Long, Integer> validarYNormalizar(StockReservationRequest request) {
        if (request == null || request.checkoutId() == null || request.checkoutId().isBlank()
                || request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "checkoutId y al menos un ítem son obligatorios.");
        }
        if (request.items().stream().anyMatch(java.util.Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cada ítem debe tener peliculaId y cantidad positiva.");
        }
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        request.items().stream()
                .sorted(Comparator.comparing(StockReservationRequest.Item::peliculaId,
                        Comparator.nullsFirst(Long::compareTo)))
                .forEach(item -> {
                    if (item == null || item.peliculaId() == null
                            || item.cantidad() == null || item.cantidad() <= 0) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "Cada ítem debe tener peliculaId y cantidad positiva.");
                    }
                    quantities.merge(item.peliculaId(), item.cantidad(), Math::addExact);
                });
        return quantities;
    }

    private static Map<Long, Integer> cantidades(List<StockReservationLine> items) {
        return items.stream().collect(Collectors.toMap(
                StockReservationLine::peliculaId,
                StockReservationLine::cantidad,
                Math::addExact,
                LinkedHashMap::new));
    }
}
