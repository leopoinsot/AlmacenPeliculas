package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "processed_rating_events", uniqueConstraints = {
        @UniqueConstraint(name = "uk_processed_rating_id", columnNames = "rating_id")
})
public class ProcessedRatingEvent {

    @Id
    @Column(length = 36)
    private String eventId;

    @Column(name = "rating_id", nullable = false, unique = true)
    private String ratingId;

    @Column(nullable = false)
    private Instant processedAt;

    protected ProcessedRatingEvent() {
    }

    public ProcessedRatingEvent(String eventId, String ratingId, Instant processedAt) {
        this.eventId = eventId;
        this.ratingId = ratingId;
        this.processedAt = processedAt;
    }
}
