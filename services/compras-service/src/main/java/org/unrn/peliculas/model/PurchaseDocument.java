package org.unrn.peliculas.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document("purchases")
public class PurchaseDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String checkoutId;

    private String subject;
    private String idempotencyKey;
    private CheckoutState state;
    private Instant fecha;
    private CustomerSnapshot customer;
    private List<PurchaseItemSnapshot> items;
    private Long subtotalMinor;
    private Long descuentoAplicadoMinor;
    private Long totalFinalMinor;
    private String currency;

    protected PurchaseDocument() {
    }

    public PurchaseDocument(CheckoutAttempt attempt, String purchaseId) {
        this.id = purchaseId;
        this.checkoutId = attempt.checkoutId();
        this.subject = attempt.subject();
        this.idempotencyKey = attempt.idempotencyKey();
        this.state = CheckoutState.PENDING_STOCK_CONFIRMATION;
        this.fecha = attempt.createdAt();
        this.customer = attempt.customer();
        this.items = attempt.items();
        this.subtotalMinor = attempt.subtotalMinor();
        this.descuentoAplicadoMinor = attempt.descuentoAplicadoMinor();
        this.totalFinalMinor = attempt.totalFinalMinor();
        this.currency = attempt.currency();
    }

    public void confirmar() {
        state = CheckoutState.CONFIRMED;
    }

    public void fallar(CheckoutState terminalState) {
        if (terminalState != CheckoutState.FAILED && terminalState != CheckoutState.EXPIRED) {
            throw new IllegalArgumentException("Estado final de compra inválido.");
        }
        state = terminalState;
    }

    public String id() { return id; }
    public String checkoutId() { return checkoutId; }
    public String subject() { return subject; }
    public String idempotencyKey() { return idempotencyKey; }
    public CheckoutState state() { return state; }
    public Instant fecha() { return fecha; }
    public CustomerSnapshot customer() { return customer; }
    public List<PurchaseItemSnapshot> items() { return items == null ? List.of() : List.copyOf(items); }
    public long subtotalMinor() {
        return subtotalMinor == null
                ? items().stream().mapToLong(PurchaseItemSnapshot::subtotalMinor).sum()
                : subtotalMinor;
    }
    public long descuentoAplicadoMinor() {
        return descuentoAplicadoMinor == null
                ? items().stream().mapToLong(PurchaseItemSnapshot::totalDiscountMinor).sum()
                : descuentoAplicadoMinor;
    }
    public long totalFinalMinor() {
        return totalFinalMinor == null
                ? Math.subtractExact(subtotalMinor(), descuentoAplicadoMinor())
                : totalFinalMinor;
    }
    public String currency() { return currency == null ? "ARS" : currency; }
}
