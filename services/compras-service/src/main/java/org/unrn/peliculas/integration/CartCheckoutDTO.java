package org.unrn.peliculas.integration;

import java.util.List;

public record CartCheckoutDTO(Long idCarrito, Object cliente, List<ItemDTO> items) {
    public record ItemDTO(Long idItemCarrito, CatalogoMovieDTO pelicula) {
    }
}
