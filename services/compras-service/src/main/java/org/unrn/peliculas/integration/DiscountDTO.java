package org.unrn.peliculas.integration;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DiscountDTO(
        Long idDescuento,
        Long peliculaId,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin,
        BigDecimal porcentaje,
        boolean publicado
) {
}
