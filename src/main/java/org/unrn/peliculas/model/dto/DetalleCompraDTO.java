package org.unrn.peliculas.model.dto;
public record DetalleCompraDTO(
        Long idDetalleCompra,
        PeliculaDTO pelicula,
        int cantidad,
        Double precioUnitario
) {
}
