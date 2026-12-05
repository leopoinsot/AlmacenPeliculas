package org.unrn.peliculas.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document("checkout_attempts")
@CompoundIndex(name = "checkout_subject_idempotency_unique",
        def = "{'subject': 1, 'idempotencyKey': 1}", unique = true)
public class CheckoutAttempt {

    @Id
    private String checkoutId;

    private String subject;
    private String idempotencyKey;
    private CheckoutState state;
    private Instant createdAt;
    private Instant updatedAt;
    private CustomerSnapshot customer;
    private List<PurchaseItemSnapshot> items;
    private long subtotalMinor;
    private long descuentoAplicadoMinor;
    private long totalFinalMinor;
    private String currency;
    private String failureReason;
    private boolean cartCleared;

    protected CheckoutAttempt() {
    }

    public CheckoutAttempt(String checkoutId, String subject, String idempotencyKey, Instant now) {
        this.checkoutId = checkoutId;
        this.subject = subject;
        this.idempotencyKey = idempotencyKey;
        this.state = CheckoutState.RECEIVED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void prepare(
            CustomerSnapshot customer,
            List<PurchaseItemSnapshot> items,
            long subtotalMinor,
            long discountMinor,
            long totalFinalMinor,
            String currency,
            Instant now) {
        this.customer = customer;
        this.items = List.copyOf(items);
        this.subtotalMinor = subtotalMinor;
        this.descuentoAplicadoMinor = discountMinor;
        this.totalFinalMinor = totalFinalMinor;
        this.currency = currency;
        this.state = CheckoutState.PREPARED;
        this.updatedAt = now;
    }

    public void pending(Instant now) {
        state = CheckoutState.PENDING_STOCK_CONFIRMATION;
        updatedAt = now;
    }

    public void confirmed(Instant now) {
        state = CheckoutState.CONFIRMED;
        updatedAt = now;
        failureReason = null;
    }

    public void failed(String reason, boolean expired, Instant now) {
        state = expired ? CheckoutState.EXPIRED : CheckoutState.FAILED;
        failureReason = reason;
        updatedAt = now;
    }

    public void cartCleared(Instant now) {
        cartCleared = true;
        updatedAt = now;
    }

    public String checkoutId() { return checkoutId; }
    public String subject() { return subject; }
    public String idempotencyKey() { return idempotencyKey; }
    public CheckoutState state() { return state; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
    public CustomerSnapshot customer() { return customer; }
    public List<PurchaseItemSnapshot> items() { return items == null ? List.of() : List.copyOf(items); }
    public long subtotalMinor() { return subtotalMinor; }
    public long descuentoAplicadoMinor() { return descuentoAplicadoMinor; }
    public long totalFinalMinor() { return totalFinalMinor; }
    public String currency() { return currency; }
    public String failureReason() { return failureReason; }
    public boolean isCartCleared() { return cartCleared; }
}
