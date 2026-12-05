package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CheckoutState;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.model.PurchaseOutboxEvent;
import org.unrn.peliculas.repository.CheckoutAttemptRepository;
import org.unrn.peliculas.repository.PurchaseOutboxRepository;
import org.unrn.peliculas.repository.PurchaseRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurchasePersistenceServiceTest {

    @Mock
    private CheckoutAttemptRepository attemptRepository;
    @Mock
    private PurchaseRepository purchaseRepository;
    @Mock
    private PurchaseOutboxRepository outboxRepository;

    @Test
    void confirmaCompraYOutboxConEnvelopeYMontosEnUnidadesMenores() throws Exception {
        ObjectMapper mapper = JsonMapper.builder().build();
        PurchasePersistenceService persistence = new PurchasePersistenceService(
                attemptRepository, purchaseRepository, outboxRepository, mapper);
        CheckoutAttempt attempt = new CheckoutAttempt("checkout-1", "sub-1", "key", Instant.now());
        attempt.prepare(new org.unrn.peliculas.model.CustomerSnapshot("Ana", "Doe", "ana@example.test"),
                List.of(new org.unrn.peliculas.model.PurchaseItemSnapshot(
                        "detail", 7L, "Film", LocalDate.of(2020, 1, 1), List.of(), List.of(),
                        "DVD", "Accion", "Sinopsis", "Nuevo", "small", "large",
                        4, 2, 23750, 1250, 50000)),
                50000, 2500, 47500, "ARS", Instant.now());
        PurchaseDocument purchase = new PurchaseDocument(attempt, "purchase-1");
        when(purchaseRepository.findByCheckoutId("checkout-1")).thenReturn(Optional.of(purchase));
        when(outboxRepository.existsById(any())).thenReturn(false);
        when(purchaseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(attemptRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        persistence.confirmAndWriteOutbox(attempt);

        ArgumentCaptor<PurchaseOutboxEvent> outboxCaptor = ArgumentCaptor.forClass(PurchaseOutboxEvent.class);
        verify(outboxRepository).save(outboxCaptor.capture());
        var event = mapper.readTree(outboxCaptor.getValue().eventJson());
        assertThat(event.path("eventType").asString()).isEqualTo("compras.compra.realizada");
        assertThat(event.path("eventVersion").asInt()).isEqualTo(1);
        assertThat(event.path("aggregateId").asString()).isEqualTo("purchase-1");
        assertThat(event.path("payload").path("subtotalMinor").asLong()).isEqualTo(50000);
        assertThat(event.path("payload").path("descuentoAplicadoMinor").asLong()).isEqualTo(2500);
        assertThat(event.path("payload").path("totalFinalMinor").asLong()).isEqualTo(47500);
        assertThat(event.path("payload").path("items").get(0).path("precioUnitarioSnapshotMinor").asLong())
                .isEqualTo(25000);
        assertThat(event.path("payload").path("items").get(0).path("subtotalMinor").asLong())
                .isEqualTo(50000);
        assertThat(purchase.state()).isEqualTo(org.unrn.peliculas.model.CheckoutState.CONFIRMED);
        verify(attemptRepository).save(attempt);
    }

    @Test
    void persistePendienteCreandoDocumentoYNoReescribeCompraConfirmada() {
        PurchasePersistenceService persistence = persistence();
        CheckoutAttempt attempt = preparedAttempt("checkout-pending");
        when(purchaseRepository.findByCheckoutId("checkout-pending"))
                .thenReturn(Optional.empty(), Optional.of(confirmedDocument(attempt)));
        when(purchaseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(attemptRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        PurchaseDocument created = persistence.persistPending(attempt);

        assertThat(created.state()).isEqualTo(CheckoutState.PENDING_STOCK_CONFIRMATION);
        assertThat(created.subject()).isEqualTo("sub-1");
        assertThat(created.idempotencyKey()).isEqualTo("key");
        assertThat(attempt.state()).isEqualTo(CheckoutState.PENDING_STOCK_CONFIRMATION);
        verify(purchaseRepository).save(created);

        assertThat(persistence.persistPending(attempt).state()).isEqualTo(CheckoutState.CONFIRMED);
        verify(attemptRepository).save(attempt);
    }

    @Test
    void noDuplicaOutboxExistenteYRechazaCompraTerminal() {
        PurchasePersistenceService persistence = persistence();
        CheckoutAttempt attempt = preparedAttempt("checkout-1");
        PurchaseDocument purchase = new PurchaseDocument(attempt, "purchase-1");
        when(purchaseRepository.findByCheckoutId("checkout-1")).thenReturn(Optional.of(purchase));
        when(outboxRepository.existsById(any())).thenReturn(true);
        when(purchaseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(attemptRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        persistence.confirmAndWriteOutbox(attempt);

        verify(outboxRepository, never()).save(any());
        PurchaseDocument failed = new PurchaseDocument(attempt, "failed");
        failed.fallar(CheckoutState.FAILED);
        when(purchaseRepository.findByCheckoutId("checkout-1")).thenReturn(Optional.of(failed));
        assertThatThrownBy(() -> persistence.confirmAndWriteOutbox(attempt))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No se puede confirmar una compra terminada.");
    }

    @Test
    void actualizaEstadosDeFalloYCarrito() {
        PurchasePersistenceService persistence = persistence();
        CheckoutAttempt attempt = preparedAttempt("checkout-1");
        PurchaseDocument purchase = new PurchaseDocument(attempt, "purchase-1");
        when(purchaseRepository.findByCheckoutId("checkout-1")).thenReturn(Optional.of(purchase));
        when(purchaseRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(attemptRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        persistence.markFailed(attempt, "reservation expired", true);
        assertThat(attempt.state()).isEqualTo(CheckoutState.EXPIRED);
        assertThat(attempt.failureReason()).isEqualTo("reservation expired");
        assertThat(purchase.state()).isEqualTo(CheckoutState.EXPIRED);

        persistence.markCartCleared(attempt);
        assertThat(attempt.isCartCleared()).isTrue();
        verify(attemptRepository, org.mockito.Mockito.times(2)).save(attempt);
    }

    private PurchasePersistenceService persistence() {
        return new PurchasePersistenceService(attemptRepository, purchaseRepository, outboxRepository,
                JsonMapper.builder().build());
    }

    private static CheckoutAttempt preparedAttempt(String id) {
        CheckoutAttempt attempt = new CheckoutAttempt(id, "sub-1", "key", Instant.now());
        attempt.prepare(new org.unrn.peliculas.model.CustomerSnapshot("Ana", "Doe", "ana@example.test"),
                List.of(new org.unrn.peliculas.model.PurchaseItemSnapshot(
                        "detail", 7L, "Film", LocalDate.of(2020, 1, 1), List.of(), List.of(),
                        "DVD", "Accion", "Sinopsis", "Nuevo", "small", "large",
                        4, 2, 23750, 1250, 50000)),
                50000, 2500, 47500, "ARS", Instant.now());
        return attempt;
    }

    private static PurchaseDocument confirmedDocument(CheckoutAttempt attempt) {
        PurchaseDocument purchase = new PurchaseDocument(attempt, "purchase-confirmed");
        purchase.confirmar();
        return purchase;
    }
}
