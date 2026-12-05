package org.unrn.peliculas.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DescuentoRequest(
        Long peliculaId,
        BigDecimal porcentaje,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin
) {
}
