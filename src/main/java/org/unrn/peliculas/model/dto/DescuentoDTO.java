package org.unrn.peliculas.model.dto;
import java.time.LocalDateTime;

public record DescuentoDTO(
        Long idDescuento,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin,
        Double montoADescontar,
        Boolean publicado
) {
}