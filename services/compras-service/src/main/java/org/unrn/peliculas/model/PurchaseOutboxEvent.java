package org.unrn.peliculas.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("purchase_outbox")
public class PurchaseOutboxEvent {

    @Id
    private String eventId;

    @Indexed
    private Instant createdAt;

    private String eventType;
    private String aggregateId;
    private String eventJson;
    private Instant publishedAt;
    private int attempts;
    private String lastError;

    protected PurchaseOutboxEvent() {
    }

    public PurchaseOutboxEvent(
            String eventId,
            String eventType,
            String aggregateId,
            String eventJson,
            Instant createdAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.eventJson = eventJson;
        this.createdAt = createdAt;
    }

    public void markPublished(Instant now) {
        publishedAt = now;
        lastError = null;
    }

    public void markFailed(String reason) {
        attempts++;
        lastError = reason;
    }

    public String eventId() { return eventId; }
    public Instant createdAt() { return createdAt; }
    public String eventType() { return eventType; }
    public String aggregateId() { return aggregateId; }
    public String eventJson() { return eventJson; }
    public Instant publishedAt() { return publishedAt; }
    public int attempts() { return attempts; }
    public String lastError() { return lastError; }
}
