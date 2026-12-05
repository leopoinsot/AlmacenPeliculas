package org.unrn.peliculas.model.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "stock_reservations")
public class StockReservation {

    @Id
    private String checkoutId;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    private Instant createdAt;
    private Instant expiresAt;
    private Instant completedAt;

    @ElementCollection
    @CollectionTable(name = "stock_reservation_items",
            joinColumns = @JoinColumn(name = "checkout_id"))
    @OrderBy("peliculaId ASC")
    private List<StockReservationLine> items;

    @Version
    private Long version;

    protected StockReservation() {
    }

    public StockReservation(String checkoutId, List<StockReservationLine> items, Instant now, Instant expiresAt) {
        this.checkoutId = checkoutId;
        this.items = List.copyOf(items);
        this.createdAt = now;
        this.expiresAt = expiresAt;
        this.status = ReservationStatus.ACTIVE;
    }

    public void confirmar(Instant now) {
        status = ReservationStatus.CONFIRMED;
        completedAt = now;
    }

    public void liberar(ReservationStatus terminalStatus, Instant now) {
        if (terminalStatus != ReservationStatus.RELEASED && terminalStatus != ReservationStatus.EXPIRED) {
            throw new IllegalArgumentException("Estado final inválido para una liberación.");
        }
        status = terminalStatus;
        completedAt = now;
    }

    public String checkoutId() {
        return checkoutId;
    }

    public ReservationStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Instant completedAt() {
        return completedAt;
    }

    public List<StockReservationLine> items() {
        return List.copyOf(items);
    }

    public enum ReservationStatus {
        ACTIVE,
        CONFIRMED,
        RELEASED,
        EXPIRED
    }
}
