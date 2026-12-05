package org.unrn.peliculas.model.dto;
import java.util.List;

public record CarritoDTO(
        Long idCarrito,
        ClienteCarritoDTO cliente,
        List<ItemCarritoDTO> items
) {
}
