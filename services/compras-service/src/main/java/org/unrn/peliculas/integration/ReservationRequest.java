package org.unrn.peliculas.integration;

import java.util.List;

public record ReservationRequest(String checkoutId, List<Item> items) {
    public record Item(Long peliculaId, int cantidad) {
    }
}
