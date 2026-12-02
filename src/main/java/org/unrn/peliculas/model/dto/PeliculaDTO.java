package org.unrn.peliculas.model.dto;

import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;

import java.time.LocalDate;
import java.util.List;

public record PeliculaDTO(
        Long idPelicula,
        String titulo,
        LocalDate fechaSalida,
        List<ActorDTO> actores,
        List<DirectorDTO> directores,
        Formato formato,
        Genero genero,
        String sinopsis,
        String condicion,
        String imagenChica,
        String imagenGrande,
        Double precio,
        Double precioUnitarioConDescuento,
        int stock

) {
}
