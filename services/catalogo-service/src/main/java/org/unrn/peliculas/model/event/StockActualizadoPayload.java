package org.unrn.peliculas.model.event;

public record StockActualizadoPayload(
        Long peliculaId,
        int stockDisponible,
        long stockVersion,
        String motivo
) {
}
