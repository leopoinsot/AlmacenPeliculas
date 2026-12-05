package org.unrn.peliculas.service;

import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.Optional;

public interface CatalogoPort {
    Optional<PeliculaCatalogoDTO> consultarPelicula(Long peliculaId);
}
