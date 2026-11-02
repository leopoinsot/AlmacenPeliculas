package org.unrn.peliculas.model.dto;
import java.util.List;

public record CarritoDTO(
        Long idCarrito,
        Long idCliente,
        List<ItemCarritoDTO> items
) {
}
