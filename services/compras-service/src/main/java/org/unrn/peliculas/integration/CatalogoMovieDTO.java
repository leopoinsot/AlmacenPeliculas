package org.unrn.peliculas.integration;

import java.time.LocalDate;
import java.util.List;

public record CatalogoMovieDTO(
        Long idPelicula,
        String titulo,
        LocalDate fechaSalida,
        List<ActorDTO> actores,
        List<DirectorDTO> directores,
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
    public record ActorDTO(Long idActor, String actor) {
    }

    public record DirectorDTO(Long idDirector, String director) {
    }
}
