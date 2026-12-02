package org.unrn.peliculas.model.dto;

import java.util.List;

public record ClienteDTO(
        Long idCliente,
        String nombre,
        String apellido,
        String email,
        CarritoDTO carrito,
        List<CompraDTO> compras
) {
}
