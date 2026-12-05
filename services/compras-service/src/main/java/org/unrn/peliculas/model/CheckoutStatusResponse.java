package org.unrn.peliculas.model;

import java.time.Instant;

public record CheckoutStatusResponse(
        String checkoutId,
        String estado,
        Instant actualizadoEn,
        CompraResponse compra
) {
}
