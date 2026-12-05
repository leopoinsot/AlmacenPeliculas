package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "notification_deliveries")
public class NotificationDelivery {

    @Id
    @Column(name = "compra_id", length = 100)
    private String compraId;

    @Column(nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(nullable = false)
    private Instant deliveredAt;

    protected NotificationDelivery() {
    }

    public NotificationDelivery(String compraId, String eventId) {
        this.compraId = compraId;
        this.eventId = eventId;
    }

    public void markDelivered(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String compraId() { return compraId; }
    public String eventId() { return eventId; }
    public Instant deliveredAt() { return deliveredAt; }
}
