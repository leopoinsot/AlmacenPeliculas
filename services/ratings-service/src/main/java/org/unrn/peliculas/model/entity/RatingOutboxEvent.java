package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "ratings_outbox")
public class RatingOutboxEvent {

    @Id
    @Column(length = 36)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String aggregateId;

    @Lob
    @Column(nullable = false)
    private String eventJson;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant publishedAt;
    private String lastError;

    @Version
    private long rowVersion;

    protected RatingOutboxEvent() {
    }

    public RatingOutboxEvent(
            String eventId, String eventType, String aggregateId, String eventJson, Instant createdAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.eventJson = eventJson;
        this.createdAt = createdAt;
    }

    public void published(Instant at) {
        publishedAt = at;
        lastError = null;
    }

    public void failed(String error) {
        lastError = error;
    }

    public String eventId() { return eventId; }
    public String eventType() { return eventType; }
    public String eventJson() { return eventJson; }
    public Instant createdAt() { return createdAt; }
    public Instant publishedAt() { return publishedAt; }
}
