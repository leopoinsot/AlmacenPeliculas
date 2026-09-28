package org.unrn.peliculas.service;

import org.unrn.peliculas.model.dto.PeliculaDTO;

import java.util.List;

public interface IPeliculaService {

    PeliculaDTO crearPelicula(PeliculaDTO peliculaDto);

    PeliculaDTO obtenerPelicula(Long id);

    List<PeliculaDTO> obtenerPeliculas(int page);

    PeliculaDTO actualizarPelicula(Long id, PeliculaDTO peliculaDTO);

    void eliminarPelicula(Long id);
}
