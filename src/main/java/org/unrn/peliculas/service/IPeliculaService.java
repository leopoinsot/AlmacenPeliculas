package org.unrn.peliculas.service;

import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;

import java.util.List;

public interface IPeliculaService {

    PeliculaDTO crearPelicula(PeliculaDTO peliculaDto);

    PeliculaDTO obtenerPelicula(Long id);

    List<PeliculaDTO> obtenerPeliculas(int page);

    PeliculaDTO actualizarPelicula(Long id, PeliculaDTO peliculaDTO);

    void eliminarPelicula(Long id);

    // ACTORES
    List<ActorDTO> obtenerActores();
    ActorDTO crearActor(ActorDTO dto);
    void eliminarActor(Long id);

    // DIRECTORES
    List<DirectorDTO> obtenerDirectores();
    DirectorDTO crearDirector(DirectorDTO dto);
    void eliminarDirector(Long id);
}
