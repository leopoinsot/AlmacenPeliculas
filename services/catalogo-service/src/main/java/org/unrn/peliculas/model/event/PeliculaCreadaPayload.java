package org.unrn.peliculas.model.event;

public record PeliculaCreadaPayload(
        Long peliculaId,
        String titulo,
        String imagenChica,
        boolean activo,
        long precioCacheMinor,
        String moneda,
        long peliculaVersion
) {
}
