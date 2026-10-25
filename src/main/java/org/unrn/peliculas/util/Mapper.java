package org.unrn.peliculas.util;

import org.springframework.stereotype.Component;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;

import java.util.List;

@Component
public class Mapper {

    public static PeliculaDTO peliculaToDTO(Pelicula p) {
        if (p == null) return null;

        List<ActorDTO> actoresDTO = (p.getActores() != null)
                ? p.getActores().stream().map(Mapper::actorToDTO).toList()
                : List.of();

        List<DirectorDTO> directoresDTO = (p.getDirectores() != null)
                ? p.getDirectores().stream().map(Mapper::directorToDTO).toList()
                : List.of();

        return new PeliculaDTO(
                p.getId(),
                p.getTitulo(),
                p.getFechaSalida(),
                actoresDTO,
                directoresDTO,
                p.getFormato(),
                p.getGenero(),
                p.getSinopsis(),
                p.getCondicion(),
                p.getImagenChica(),
                p.getImagenGrande(),
                p.getPrecio(),
                p.getStock()
        );
    }

    public static ActorDTO actorToDTO(Actor a) {
        if (a == null) return null;
        return new ActorDTO(a.getIdActor(), a.getActor());
    }

    public static DirectorDTO directorToDTO(Director d) {
        if (d == null) return null;
        return new DirectorDTO(d.getIdDirector(), d.getDirector());
    }
}