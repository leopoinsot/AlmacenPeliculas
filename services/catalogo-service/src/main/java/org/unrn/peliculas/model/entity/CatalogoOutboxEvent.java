package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "catalogo_outbox")
public class CatalogoOutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String aggregateId;

    @Column(nullable = false)
    private long sequence;

    @Lob
    @Column(nullable = false)
    private String eventJson;

    @Column
    private Instant publishedAt;

    @Version
    private long rowVersion;

    protected CatalogoOutboxEvent() {
    }

    public CatalogoOutboxEvent(
            String eventId,
            String eventType,
            String aggregateId,
            long sequence,
            String eventJson) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.sequence = sequence;
        this.eventJson = eventJson;
    }

    public void marcarPublicado(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public Long id() {
        return id;
    }

    public String eventId() {
        return eventId;
    }

    public String eventType() {
        return eventType;
    }

    public String aggregateId() {
        return aggregateId;
    }

    public long sequence() {
        return sequence;
    }

    public String eventJson() {
        return eventJson;
    }
}
