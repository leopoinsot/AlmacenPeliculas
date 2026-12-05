package org.unrn.peliculas.model.event;

public record PeliculaEliminadaPayload(
        Long peliculaId,
        long peliculaVersion
) {
}
