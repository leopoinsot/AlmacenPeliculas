package org.unrn.peliculas.model.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CompraDTO(
        Long idCompra,
        LocalDateTime fecha,
        Double total,
        Double descuentoAplicado,
        Long idCliente,
        List<DetalleCompraDTO> detalles
) {
}