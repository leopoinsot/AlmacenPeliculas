package org.unrn.peliculas.model.dto;

import java.util.List;

public record StockReservationRequest(String checkoutId, List<Item> items) {
    public record Item(Long peliculaId, Integer cantidad) {
    }
}
