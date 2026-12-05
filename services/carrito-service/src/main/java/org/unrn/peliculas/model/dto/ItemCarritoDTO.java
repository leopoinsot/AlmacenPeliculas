package org.unrn.peliculas.model.dto;

import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

public record ItemCarritoDTO(
        Long idItemCarrito,
        PeliculaCatalogoDTO pelicula
) {
}