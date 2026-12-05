package org.unrn.peliculas.model.event;

public record PeliculaActualizadaPayload(
        Long peliculaId,
        String titulo,
        String imagenChica,
        boolean activo,
        long precioCacheMinor,
        String moneda,
        long peliculaVersion
) {
}
