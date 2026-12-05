package org.unrn.peliculas.model.dto;

public record ClienteCarritoDTO(
        Long idCliente,
        String nombre,
        String apellido,
        String email,
        Object carrito,
        Object compras
) {
}
