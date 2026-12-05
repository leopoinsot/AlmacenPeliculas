package org.unrn.peliculas.integration.catalogo;

import java.time.LocalDate;
import java.util.List;

public record PeliculaCatalogoDTO(
        Long idPelicula,
        String titulo,
        LocalDate fechaSalida,
        List<ActorCatalogoDTO> actores,
        List<DirectorCatalogoDTO> directores,
        String formato,
        String genero,
        String sinopsis,
        String condicion,
        String imagenChica,
        String imagenGrande,
        Double precio,
        Double precioUnitarioConDescuento,
        int stock
) {
}
