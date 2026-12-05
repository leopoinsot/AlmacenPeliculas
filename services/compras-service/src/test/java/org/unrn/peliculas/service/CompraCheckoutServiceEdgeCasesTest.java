package org.unrn.peliculas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.integration.CartCheckoutDTO;
import org.unrn.peliculas.integration.ComprasServiceClients;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompraCheckoutServiceEdgeCasesTest {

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
    private CompraCheckoutService service;

    @BeforeEach
    void setUp() {
        service = new CompraCheckoutService(attemptRepository, purchaseRepository, serviceClients,
                persistenceService, responseMapper, "ARS");
    }

    @Test
    void rechazaIdentidadIncompletaYClavesIdempotentesInvalidas() {
        Jwt noEmail = Jwt.withTokenValue("token").header("alg", "none").subject("subject")
                .claim("given_name", "Ana").claim("family_name", "Doe").build();
        assertStatus(() -> service.checkout(noEmail, "key"), HttpStatus.FORBIDDEN);
        assertStatus(() -> service.checkout(jwt(), " \t"), HttpStatus.BAD_REQUEST);
        assertStatus(() -> service.checkout(jwt(), "x".repeat(201)), HttpStatus.BAD_REQUEST);
        assertStatus(() -> service.ownedAttempt("checkout", "owner"), HttpStatus.NOT_FOUND);
    }

    @Test
    void reusaCompraConfirmadaYNoFallaSiNoPuedeVaciarElCarrito() {
        CheckoutAttempt attempt = prepared("checkout-1", CheckoutState.CONFIRMED);
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(attempt));
        PurchaseDocument purchase = new PurchaseDocument(attempt, "purchase-1");
        purchase.confirmar();
        when(purchaseRepository.findByCheckoutId("checkout-1")).thenReturn(Optional.of(purchase));
        when(responseMapper.from(purchase)).thenReturn(response("CONFIRMED"));
        doThrow(new ResourceAccessException("offline")).when(serviceClients).vaciarCarrito();

        assertThat(service.checkout(jwt(), " key ").confirmed()).isTrue();
        verify(persistenceService, never()).markCartCleared(any());

        CheckoutAttempt alreadyCleared = prepared("checkout-1", CheckoutState.CONFIRMED);
        alreadyCleared.cartCleared(Instant.now());
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(alreadyCleared));
        when(purchaseRepository.findByCheckoutId("checkout-1")).thenReturn(Optional.of(purchase));
        assertThat(service.checkout(jwt(), "key").confirmed()).isTrue();
        verify(serviceClients, org.mockito.Mockito.times(1)).vaciarCarrito();
    }

    @Test
    void devuelveConflictoParaCheckoutTerminalYOcultaIntentoDeOtroUsuario() {
        CheckoutAttempt failed = prepared("checkout-failed", CheckoutState.FAILED);
        failed.failed("finished", false, Instant.now());
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(failed));
        assertStatus(() -> service.checkout(jwt(), "key"), HttpStatus.CONFLICT);

        when(attemptRepository.findById("checkout-failed")).thenReturn(Optional.of(failed));
        assertStatus(() -> service.ownedAttempt("checkout-failed", "other"), HttpStatus.NOT_FOUND);
        when(attemptRepository.findById("missing")).thenReturn(Optional.empty());
        assertStatus(() -> service.ownedAttempt("missing", "subject"), HttpStatus.NOT_FOUND);
    }

    @Test
    void fallaEnFormaControladaAnteCarritoInaccesibleOVacio() {
        CheckoutAttempt attempt = received("checkout-1");
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(attempt));
        when(serviceClients.obtenerCarritoCheckout())
                .thenThrow(new ResourceAccessException("offline"))
                .thenReturn(new CartCheckoutDTO(1L, null, List.of()));
        assertStatus(() -> service.checkout(jwt(), "key"), HttpStatus.SERVICE_UNAVAILABLE);

        assertStatus(() -> service.checkout(jwt(), "key"), HttpStatus.CONFLICT);
        verify(persistenceService).markFailed(eq(attempt), eq("El carrito está vacío."), eq(false));
    }

    @Test
    void marcaReservaLiberadaComoFallidaYNoContinuaElCheckout() {
        CheckoutAttempt attempt = prepared("checkout-1", CheckoutState.PREPARED);
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(attempt));
        when(serviceClients.reservar(any(ReservationRequest.class)))
                .thenReturn(reservation("checkout-1", ReservationState.EXPIRED));

        assertStatus(() -> service.checkout(jwt(), "key"), HttpStatus.CONFLICT);

        verify(persistenceService).markFailed(attempt, "La reserva de stock ya no está activa.", true);
        verify(persistenceService, never()).persistPending(any());
    }

    @Test
    void convierteRechazoDelCatalogoAlReservarEnConflicto() {
        CheckoutAttempt attempt = prepared("checkout-1", CheckoutState.PREPARED);
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(attempt));
        when(serviceClients.reservar(any(ReservationRequest.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST));

        assertStatus(() -> service.checkout(jwt(), "key"), HttpStatus.CONFLICT);

        verify(persistenceService).markFailed(attempt, "Catálogo rechazó la reserva de stock.", false);
    }

    @Test
    void dejaPendienteCuandoNoPuedeConsultarLaReserva() {
        CheckoutAttempt attempt = prepared("checkout-1", CheckoutState.PENDING_STOCK_CONFIRMATION);
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.of(attempt));
        when(serviceClients.consultarReserva("checkout-1")).thenReturn(Optional.empty());

        assertStatus(() -> service.checkout(jwt(), "key"), HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void resuelveColisionDeClaveIdempotenteConsultandoIntentoExistente() {
        CheckoutAttempt existing = prepared("checkout-1", CheckoutState.PENDING_STOCK_CONFIRMATION);
        when(attemptRepository.findBySubjectAndIdempotencyKey("subject", "key"))
                .thenReturn(Optional.empty(), Optional.of(existing));
        when(attemptRepository.save(any())).thenThrow(new DuplicateKeyException("duplicate"));
        when(serviceClients.consultarReserva("checkout-1"))
                .thenReturn(Optional.of(reservation("checkout-1", ReservationState.ACTIVE)));
        when(serviceClients.confirmarReserva("checkout-1"))
                .thenReturn(reservation("checkout-1", ReservationState.ACTIVE));
        when(responseMapper.pending(existing)).thenReturn(response("PENDING"));

        assertThat(service.checkout(jwt(), "key").confirmed()).isFalse();
    }

    private static CheckoutAttempt prepared(String id, CheckoutState state) {
        CheckoutAttempt attempt = received(id);
        attempt.prepare(new CustomerSnapshot("Ana", "Doe", "ana@example.test"),
                List.of(new PurchaseItemSnapshot("detail", 7L, "Film", LocalDate.of(2020, 1, 1),
                        List.of(), List.of(), "DVD", "Accion", "Sinopsis", "Nuevo",
                        "small", "large", 5, 1, 2500, 0, 2500)),
                2500, 0, 2500, "ARS", Instant.now());
        if (state == CheckoutState.CONFIRMED) {
            attempt.confirmed(Instant.now());
        } else if (state == CheckoutState.PENDING_STOCK_CONFIRMATION) {
            attempt.pending(Instant.now());
        }
        return attempt;
    }

    private static CheckoutAttempt received(String id) {
        return new CheckoutAttempt(id, "subject", "key", Instant.now());
    }

    private static ReservationResponse reservation(String id, ReservationState state) {
        return new ReservationResponse(id, state, Instant.now().plusSeconds(30), null, List.of());
    }

    private static Jwt jwt() {
        return Jwt.withTokenValue("token").header("alg", "none").subject("subject")
                .claim("email", "ana@example.test").claim("given_name", "Ana")
                .claim("family_name", "Doe").build();
    }

    private static org.unrn.peliculas.model.CompraResponse response(String state) {
        return new org.unrn.peliculas.model.CompraResponse("purchase", java.time.LocalDateTime.now(),
                25.0, 0.0, null, List.of(), state, "ARS", 2500, 0, 2500);
    }

    private static void assertStatus(Runnable operation, HttpStatus expected) {
        assertThatThrownBy(operation::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatusCode.valueOf(expected.value())));
    }
}
