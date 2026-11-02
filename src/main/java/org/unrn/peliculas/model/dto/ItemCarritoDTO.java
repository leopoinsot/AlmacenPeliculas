package org.unrn.peliculas.model.dto;

public record ItemCarritoDTO(
        Long idItemCarrito,
        PeliculaDTO pelicula,
        Double precioUnitario,
        Double precioUnitarioConDescuento
) {
}