package org.unrn.peliculas.integration;

import org.unrn.peliculas.model.ReservationState;

import java.time.Instant;
import java.util.List;

public record ReservationResponse(
        String checkoutId,
        ReservationState estado,
        Instant expiresAt,
        Instant completedAt,
        List<Item> items
) {
    public record Item(Long peliculaId, int cantidad) {
    }
}
