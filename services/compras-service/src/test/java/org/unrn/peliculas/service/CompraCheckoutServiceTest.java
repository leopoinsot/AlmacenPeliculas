package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.integration.CartCheckoutDTO;
import org.unrn.peliculas.integration.CatalogoMovieDTO;
import org.unrn.peliculas.integration.ComprasServiceClients;
import org.unrn.peliculas.integration.DiscountDTO;
import org.unrn.peliculas.integration.ReservationRequest;
import org.unrn.peliculas.integration.ReservationResponse;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CheckoutState;
import org.unrn.peliculas.model.CompraResponse;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.model.ReservationState;
import org.unrn.peliculas.repository.CheckoutAttemptRepository;
import org.unrn.peliculas.repository.PurchaseRepository;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompraCheckoutServiceTest {

    @Mock
    private CheckoutAttemptRepository attemptRepository;
    @Mock
    private PurchaseRepository purchaseRepository;
    @Mock
    private ComprasServiceClients serviceClients;
    @Mock
    private PurchasePersistenceService persistenceService;
    @Mock
    private CompraResponseMapper responseMapper;
    private CompraCheckoutService checkoutService;

    @BeforeEach
    void setUp() {
        checkoutService = new CompraCheckoutService(
                attemptRepository, purchaseRepository, serviceClients,
                persistenceService, responseMapper, "ARS");
    }

    @Test
    void ejecutaReservaPersistenciaConfirmacionOutboxYVaciadoEnOrden() {
        when(attemptRepository.findBySubjectAndIdempotencyKey("user-sub", "key-1"))
                .thenReturn(Optional.empty());
        AtomicReference<CheckoutAttempt> savedAttempt = new AtomicReference<>();
        when(attemptRepository.save(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            savedAttempt.set(attempt);
            return attempt;
        });
        when(attemptRepository.findById(any())).thenAnswer(invocation ->
                Optional.ofNullable(savedAttempt.get()));
        when(serviceClients.obtenerCarritoCheckout()).thenReturn(cart());
        when(serviceClients.obtenerPelicula(7L)).thenReturn(movie(5));
        when(serviceClients.obtenerDescuentosVigentes(any())).thenReturn(List.of());
        when(serviceClients.reservar(any(ReservationRequest.class))).thenAnswer(invocation -> {
            ReservationRequest request = invocation.getArgument(0);
            assertThat(request.items()).containsExactly(new ReservationRequest.Item(7L, 2));
            return reservation(request.checkoutId(), ReservationState.ACTIVE);
        });
        when(serviceClients.consultarReserva(any()))
                .thenAnswer(invocation -> Optional.of(reservation(invocation.getArgument(0),
                        ReservationState.ACTIVE)));
        when(serviceClients.confirmarReserva(any()))
                .thenAnswer(invocation -> reservation(invocation.getArgument(0), ReservationState.CONFIRMED));
        when(persistenceService.persistPending(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            attempt.pending(Instant.now());
            return new PurchaseDocument(attempt, attempt.checkoutId());
        });
        when(persistenceService.confirmAndWriteOutbox(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            attempt.confirmed(Instant.now());
            PurchaseDocument purchase = new PurchaseDocument(attempt, attempt.checkoutId());
            purchase.confirmar();
            return purchase;
        });
        when(responseMapper.from(any())).thenReturn(response("CONFIRMED"));

        var result = checkoutService.checkout(jwt(), "key-1");

        assertThat(result.confirmed()).isTrue();
        assertThat(result.purchase().estado()).isEqualTo("CONFIRMED");
        verify(serviceClients).confirmarReserva(any());
        verify(persistenceService).confirmAndWriteOutbox(any());
        verify(serviceClients).vaciarCarrito();
        verify(persistenceService).markCartCleared(any());
    }

    @Test
    void aplicaDescuentoPorcentualVigentePorPeliculaEnUnidadesMenores() {
        when(attemptRepository.findBySubjectAndIdempotencyKey("user-sub", "key-discount"))
                .thenReturn(Optional.empty());
        AtomicReference<CheckoutAttempt> savedAttempt = new AtomicReference<>();
        when(attemptRepository.save(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            savedAttempt.set(attempt);
            return attempt;
        });
        when(attemptRepository.findById(any())).thenAnswer(invocation ->
                Optional.ofNullable(savedAttempt.get()));
        when(serviceClients.obtenerCarritoCheckout()).thenReturn(cart());
        when(serviceClients.obtenerPelicula(7L)).thenReturn(movie(5));
        when(serviceClients.obtenerDescuentosVigentes(any())).thenReturn(List.of(
                vigente(1L, 7L, "14")));
        when(serviceClients.reservar(any())).thenAnswer(invocation -> {
            ReservationRequest request = invocation.getArgument(0);
            return reservation(request.checkoutId(), ReservationState.ACTIVE);
        });
        when(serviceClients.consultarReserva(any())).thenAnswer(invocation ->
                Optional.of(reservation(invocation.getArgument(0), ReservationState.ACTIVE)));
        when(serviceClients.confirmarReserva(any())).thenAnswer(invocation ->
                reservation(invocation.getArgument(0), ReservationState.CONFIRMED));
        when(persistenceService.persistPending(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            attempt.pending(Instant.now());
            return new PurchaseDocument(attempt, attempt.checkoutId());
        });
        when(persistenceService.confirmAndWriteOutbox(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            attempt.confirmed(Instant.now());
            PurchaseDocument purchase = new PurchaseDocument(attempt, attempt.checkoutId());
            purchase.confirmar();
            return purchase;
        });
        when(responseMapper.from(any())).thenReturn(response("CONFIRMED"));

        var result = checkoutService.checkout(jwt(), "key-discount");

        assertThat(result.confirmed()).isTrue();
        CheckoutAttempt prepared = savedAttempt.get();
        assertThat(prepared.subtotalMinor()).isEqualTo(5000);
        assertThat(prepared.descuentoAplicadoMinor()).isEqualTo(700);
        assertThat(prepared.totalFinalMinor()).isEqualTo(4300);
        assertThat(prepared.items()).singleElement().satisfies(item -> {
            assertThat(item.precioUnitarioMinor()).isEqualTo(2150);
            assertThat(item.descuentoUnitarioMinor()).isEqualTo(350);
            assertThat(item.subtotalMinor()).isEqualTo(5000);
        });
    }

    @Test
    void calculaCompraMixtaConYSinDescuentoPorPelicula() {
        CatalogoMovieDTO secondMovie = movie(8L, 5, 25.00);
        CartCheckoutDTO mixedCart = new CartCheckoutDTO(1L, null, List.of(
                new CartCheckoutDTO.ItemDTO(11L, movie(5)),
                new CartCheckoutDTO.ItemDTO(12L, secondMovie)));
        AtomicReference<CheckoutAttempt> savedAttempt = checkoutExitosoConDescuentos(
                "key-mixed-discount",
                List.of(vigente(2L, 7L, "25")),
                mixedCart,
                java.util.Map.of(7L, movie(5), 8L, secondMovie));

        assertThat(savedAttempt.get().subtotalMinor()).isEqualTo(5000);
        assertThat(savedAttempt.get().descuentoAplicadoMinor()).isEqualTo(625);
        assertThat(savedAttempt.get().totalFinalMinor()).isEqualTo(4375);
        assertThat(savedAttempt.get().items()).hasSize(2).anySatisfy(item -> {
            assertThat(item.peliculaId()).isEqualTo(7L);
            assertThat(item.precioUnitarioMinor()).isEqualTo(1875);
        }).anySatisfy(item -> {
            assertThat(item.peliculaId()).isEqualTo(8L);
            assertThat(item.precioUnitarioMinor()).isEqualTo(2500);
            assertThat(item.descuentoUnitarioMinor()).isZero();
        });
    }

    @Test
    void calculaElDescuentoSobreElSubtotalCompletoDeCadaLinea() {
        CatalogoMovieDTO lowPriceMovie = movie(7L, 5, 0.05);
        CartCheckoutDTO threeItems = new CartCheckoutDTO(1L, null, List.of(
                new CartCheckoutDTO.ItemDTO(11L, lowPriceMovie),
                new CartCheckoutDTO.ItemDTO(12L, lowPriceMovie),
                new CartCheckoutDTO.ItemDTO(13L, lowPriceMovie)));
        AtomicReference<CheckoutAttempt> savedAttempt = checkoutExitosoConDescuentos(
                "key-line-rounding",
                List.of(vigente(5L, 7L, "10")),
                threeItems,
                java.util.Map.of(7L, lowPriceMovie));

        assertThat(savedAttempt.get().subtotalMinor()).isEqualTo(15);
        assertThat(savedAttempt.get().descuentoAplicadoMinor()).isEqualTo(2);
        assertThat(savedAttempt.get().totalFinalMinor()).isEqualTo(13);
        assertThat(savedAttempt.get().items()).singleElement().satisfies(item -> {
            assertThat(item.totalDiscountMinor()).isEqualTo(2);
            assertThat(item.subtotalMinor()).isEqualTo(15);
        });
    }

    @Test
    void noAplicaDescuentosVencidosInvalidosNiGenerales() {
        LocalDateTime now = LocalDateTime.now();
        AtomicReference<CheckoutAttempt> savedAttempt = checkoutExitosoConDescuentos(
                "key-invalid-discounts",
                List.of(
                        new DiscountDTO(2L, 7L, now.minusDays(2), now.minusDays(1),
                                new BigDecimal("50"), true),
                        vigente(3L, null, "50"),
                        vigente(4L, 7L, "0")));

        assertThat(savedAttempt.get().descuentoAplicadoMinor()).isZero();
        assertThat(savedAttempt.get().totalFinalMinor()).isEqualTo(5000);
    }

    @Test
    void errorAlConfirmarConsultaEstadoYNoLiberaAnteRespuestaAmbigua() {
        CheckoutAttempt attempt = preparedAttempt("checkout-pending", CheckoutState.PENDING_STOCK_CONFIRMATION);
        when(attemptRepository.findBySubjectAndIdempotencyKey("user-sub", "key-pending"))
                .thenReturn(Optional.of(attempt));
        when(serviceClients.consultarReserva("checkout-pending"))
                .thenReturn(Optional.of(reservation("checkout-pending", ReservationState.ACTIVE)));
        when(serviceClients.confirmarReserva("checkout-pending"))
                .thenThrow(new ResourceAccessException("timeout"));
        when(responseMapper.pending(attempt)).thenReturn(response("PENDING_STOCK_CONFIRMATION"));

        var result = checkoutService.checkout(jwt(), "key-pending");

        assertThat(result.confirmed()).isFalse();
        verify(serviceClients, never()).liberarReserva(any());
        verify(persistenceService, never()).confirmAndWriteOutbox(any());
    }

    @Test
    void fallaPersistenciaIntermediaConsultaEstadoAntesDeSolicitarCompensacion() {
        when(attemptRepository.findBySubjectAndIdempotencyKey("user-sub", "key-2"))
                .thenReturn(Optional.empty());
        when(attemptRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(serviceClients.obtenerCarritoCheckout()).thenReturn(cart());
        when(serviceClients.obtenerPelicula(7L)).thenReturn(movie(5));
        when(serviceClients.obtenerDescuentosVigentes(any())).thenReturn(List.of());
        when(serviceClients.reservar(any())).thenAnswer(invocation -> {
            ReservationRequest request = invocation.getArgument(0);
            return reservation(request.checkoutId(), ReservationState.ACTIVE);
        });
        when(persistenceService.persistPending(any())).thenThrow(new IllegalStateException("mongo write failed"));
        when(purchaseRepository.findByCheckoutId(any())).thenReturn(Optional.empty());
        when(serviceClients.consultarReserva(any())).thenAnswer(invocation ->
                Optional.of(reservation(invocation.getArgument(0), ReservationState.ACTIVE)));
        when(serviceClients.liberarReserva(any())).thenAnswer(invocation ->
                reservation(invocation.getArgument(0), ReservationState.RELEASED));

        assertThatThrownBy(() -> checkoutService.checkout(jwt(), "key-2"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("No se pudo guardar");
        verify(serviceClients).liberarReserva(any());
        verify(persistenceService).markFailed(any(), any(), eq(false));
    }

    private static CheckoutAttempt preparedAttempt(String id, CheckoutState state) {
        CheckoutAttempt attempt = new CheckoutAttempt(id, "user-sub", "key-pending", Instant.now());
        attempt.prepare(new org.unrn.peliculas.model.CustomerSnapshot("Ana", "Doe", "ana@example.test"),
                List.of(new org.unrn.peliculas.model.PurchaseItemSnapshot(
                        "detail", 7L, "Film", LocalDate.of(2020, 1, 1), List.of(), List.of(),
                        "DVD", "Accion", "Sinopsis", "Nuevo", "small", "large",
                        5, 2, 1000, 0, 2000)),
                2000, 0, 2000, "ARS", Instant.now());
        if (state == CheckoutState.PENDING_STOCK_CONFIRMATION) {
            attempt.pending(Instant.now());
        }
        return attempt;
    }

    private AtomicReference<CheckoutAttempt> checkoutExitosoConDescuentos(
            String idempotencyKey, List<DiscountDTO> discounts) {
        return checkoutExitosoConDescuentos(idempotencyKey, discounts, cart(),
                java.util.Map.of(7L, movie(5)));
    }

    private AtomicReference<CheckoutAttempt> checkoutExitosoConDescuentos(
            String idempotencyKey,
            List<DiscountDTO> discounts,
            CartCheckoutDTO checkoutCart,
            java.util.Map<Long, CatalogoMovieDTO> movies) {
        when(attemptRepository.findBySubjectAndIdempotencyKey("user-sub", idempotencyKey))
                .thenReturn(Optional.empty());
        AtomicReference<CheckoutAttempt> savedAttempt = new AtomicReference<>();
        when(attemptRepository.save(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            savedAttempt.set(attempt);
            return attempt;
        });
        when(attemptRepository.findById(any())).thenAnswer(invocation ->
                Optional.ofNullable(savedAttempt.get()));
        when(serviceClients.obtenerCarritoCheckout()).thenReturn(checkoutCart);
        movies.forEach((movieId, movie) -> when(serviceClients.obtenerPelicula(movieId)).thenReturn(movie));
        when(serviceClients.obtenerDescuentosVigentes(any())).thenReturn(discounts);
        when(serviceClients.reservar(any())).thenAnswer(invocation -> {
            ReservationRequest request = invocation.getArgument(0);
            return reservation(request.checkoutId(), ReservationState.ACTIVE);
        });
        when(serviceClients.consultarReserva(any())).thenAnswer(invocation ->
                Optional.of(reservation(invocation.getArgument(0), ReservationState.ACTIVE)));
        when(serviceClients.confirmarReserva(any())).thenAnswer(invocation ->
                reservation(invocation.getArgument(0), ReservationState.CONFIRMED));
        when(persistenceService.persistPending(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            attempt.pending(Instant.now());
            return new PurchaseDocument(attempt, attempt.checkoutId());
        });
        when(persistenceService.confirmAndWriteOutbox(any())).thenAnswer(invocation -> {
            CheckoutAttempt attempt = invocation.getArgument(0);
            attempt.confirmed(Instant.now());
            PurchaseDocument purchase = new PurchaseDocument(attempt, attempt.checkoutId());
            purchase.confirmar();
            return purchase;
        });
        when(responseMapper.from(any())).thenReturn(response("CONFIRMED"));

        var result = checkoutService.checkout(jwt(), idempotencyKey);

        assertThat(result.confirmed()).isTrue();
        return savedAttempt;
    }

    private static CartCheckoutDTO cart() {
        CatalogoMovieDTO movie = movie(5);
        return new CartCheckoutDTO(1L, null, List.of(
                new CartCheckoutDTO.ItemDTO(11L, movie),
                new CartCheckoutDTO.ItemDTO(12L, movie)));
    }

    private static CatalogoMovieDTO movie(int stock) {
        return movie(7L, stock, 25.00);
    }

    private static CatalogoMovieDTO movie(long id, int stock, double price) {
        return new CatalogoMovieDTO(id, "Film", LocalDate.of(2020, 1, 1),
                List.of(new CatalogoMovieDTO.ActorDTO(1L, "Actor")),
                List.of(new CatalogoMovieDTO.DirectorDTO(2L, "Director")),
                "DVD", "Accion", "Sinopsis", "Nuevo", "small", "large",
                price, price, stock);
    }

    private static DiscountDTO vigente(Long id, Long peliculaId, String porcentaje) {
        LocalDateTime now = LocalDateTime.now();
        return new DiscountDTO(id, peliculaId, now.minusDays(1), now.plusDays(1),
                new BigDecimal(porcentaje), true);
    }

    private static ReservationResponse reservation(String checkoutId, ReservationState state) {
        return new ReservationResponse(checkoutId, state, Instant.now().plusSeconds(10), null,
                List.of(new ReservationResponse.Item(7L, 2)));
    }

    private static Jwt jwt() {
        return Jwt.withTokenValue("token").header("alg", "none")
                .subject("user-sub")
                .claim("given_name", "Ana")
                .claim("family_name", "Doe")
                .claim("email", "ana@example.test")
                .build();
    }

    private static CompraResponse response(String state) {
        return new CompraResponse("purchase", java.time.LocalDateTime.now(), 50.0, 0.0,
                new CompraResponse.ClienteResponse(null, "Ana", "Doe", "ana@example.test", null, List.of()),
                List.of(), state, "ARS", 5000, 0, 5000);
    }
}
