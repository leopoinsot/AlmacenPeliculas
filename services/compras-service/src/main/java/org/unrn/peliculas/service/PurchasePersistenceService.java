package org.unrn.peliculas.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CheckoutState;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.model.PurchaseEventEnvelope;
import org.unrn.peliculas.model.PurchaseEventPayload;
import org.unrn.peliculas.model.PurchaseItemSnapshot;
import org.unrn.peliculas.model.PurchaseOutboxEvent;
import org.unrn.peliculas.repository.CheckoutAttemptRepository;
import org.unrn.peliculas.repository.PurchaseOutboxRepository;
import org.unrn.peliculas.repository.PurchaseRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PurchasePersistenceService {

    private static final String PURCHASE_EVENT = "compras.compra.realizada";

    private final CheckoutAttemptRepository attemptRepository;
    private final PurchaseRepository purchaseRepository;
    private final PurchaseOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public PurchasePersistenceService(
            CheckoutAttemptRepository attemptRepository,
            PurchaseRepository purchaseRepository,
            PurchaseOutboxRepository outboxRepository,
            ObjectMapper objectMapper) {
        this.attemptRepository = attemptRepository;
        this.purchaseRepository = purchaseRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(transactionManager = "mongoTransactionManager")
    public PurchaseDocument persistPending(CheckoutAttempt attempt) {
        PurchaseDocument purchase = purchaseRepository.findByCheckoutId(attempt.checkoutId())
                .orElseGet(() -> purchaseRepository.save(new PurchaseDocument(attempt, attempt.checkoutId())));
        if (purchase.state() == CheckoutState.CONFIRMED) {
            return purchase;
        }
        attempt.pending(Instant.now());
        attemptRepository.save(attempt);
        return purchase;
    }

    @Transactional(transactionManager = "mongoTransactionManager")
    public PurchaseDocument confirmAndWriteOutbox(CheckoutAttempt attempt) {
        PurchaseDocument purchase = purchaseRepository.findByCheckoutId(attempt.checkoutId())
                .orElseGet(() -> purchaseRepository.save(new PurchaseDocument(attempt, attempt.checkoutId())));
        if (purchase.state() == CheckoutState.FAILED || purchase.state() == CheckoutState.EXPIRED) {
            throw new IllegalStateException("No se puede confirmar una compra terminada.");
        }
        purchase.confirmar();
        purchaseRepository.save(purchase);
        attempt.confirmed(Instant.now());
        attemptRepository.save(attempt);
        if (!outboxRepository.existsById(eventIdFor(purchase.id()))) {
            outboxRepository.save(createOutboxEvent(purchase, attempt.checkoutId()));
        }
        return purchase;
    }

    @Transactional(transactionManager = "mongoTransactionManager")
    public void markFailed(CheckoutAttempt attempt, String reason, boolean expired) {
        attempt.failed(reason, expired, Instant.now());
        attemptRepository.save(attempt);
        purchaseRepository.findByCheckoutId(attempt.checkoutId()).ifPresent(purchase -> {
            purchase.fallar(expired ? CheckoutState.EXPIRED : CheckoutState.FAILED);
            purchaseRepository.save(purchase);
        });
    }

    @Transactional(transactionManager = "mongoTransactionManager")
    public void markCartCleared(CheckoutAttempt attempt) {
        attempt.cartCleared(Instant.now());
        attemptRepository.save(attempt);
    }

    private PurchaseOutboxEvent createOutboxEvent(PurchaseDocument purchase, String checkoutId) {
        Instant occurredAt = Instant.now();
        String eventId = eventIdFor(purchase.id());
        List<PurchaseEventPayload.Item> items = purchase.items().stream()
                .map(item -> new PurchaseEventPayload.Item(
                        item.titulo(),
                        item.cantidad(),
                        Math.addExact(item.precioUnitarioMinor(), item.descuentoUnitarioMinor()),
                        item.subtotalMinor()))
                .toList();
        PurchaseEventPayload payload = new PurchaseEventPayload(
                purchase.id(),
                purchase.customer() == null ? null : purchase.customer().email(),
                purchase.customer() == null ? null : nombreCompleto(purchase.customer().nombre(),
                        purchase.customer().apellido()),
                purchase.fecha(),
                purchase.currency(),
                purchase.subtotalMinor(),
                purchase.descuentoAplicadoMinor(),
                purchase.totalFinalMinor(),
                items);
        PurchaseEventEnvelope<PurchaseEventPayload> envelope = new PurchaseEventEnvelope<>(
                eventId, PURCHASE_EVENT, 1, occurredAt, purchase.id(), checkoutId, null, payload);
        try {
            return new PurchaseOutboxEvent(
                    eventId, PURCHASE_EVENT, purchase.id(), objectMapper.writeValueAsString(envelope), occurredAt);
        } catch (JacksonException exception) {
            throw new IllegalStateException("No se pudo serializar el evento de compra confirmada.", exception);
        }
    }

    private static String eventIdFor(String purchaseId) {
        return UUID.nameUUIDFromBytes((PURCHASE_EVENT + ":" + purchaseId)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    private static String nombreCompleto(String nombre, String apellido) {
        return java.util.stream.Stream.of(nombre, apellido)
                .filter(value -> value != null && !value.isBlank())
                .collect(java.util.stream.Collectors.joining(" "));
    }
}
