package org.unrn.peliculas.model.dto;

import org.unrn.peliculas.model.entity.StockReservation;

import java.time.Instant;
import java.util.List;

public record StockReservationResponse(
        String checkoutId,
        String estado,
        Instant expiresAt,
        Instant completedAt,
        List<Item> items
) {
    public static StockReservationResponse from(StockReservation reservation) {
        return new StockReservationResponse(
                reservation.checkoutId(),
                reservation.status().name(),
                reservation.expiresAt(),
                reservation.completedAt(),
                reservation.items().stream()
                        .map(item -> new Item(item.peliculaId(), item.cantidad()))
                        .toList());
    }

    public record Item(Long peliculaId, int cantidad) {
    }
}
