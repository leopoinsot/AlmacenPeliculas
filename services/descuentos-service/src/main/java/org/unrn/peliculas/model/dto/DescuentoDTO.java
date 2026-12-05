package org.unrn.peliculas.model.dto;

import org.unrn.peliculas.model.entity.Descuento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DescuentoDTO(
        Long idDescuento,
        Long peliculaId,
        BigDecimal porcentaje,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin,
        boolean publicado
) {
    public static DescuentoDTO from(Descuento descuento) {
        return new DescuentoDTO(
                descuento.id(),
                descuento.peliculaId(),
                descuento.porcentaje(),
                descuento.fechaInicio(),
                descuento.fechaFin(),
                descuento.publicado());
    }
}
