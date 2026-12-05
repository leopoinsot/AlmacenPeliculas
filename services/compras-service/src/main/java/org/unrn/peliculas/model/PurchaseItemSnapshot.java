package org.unrn.peliculas.model;

import java.time.LocalDate;
import java.util.List;

public record PurchaseItemSnapshot(
        String detailId,
        Long peliculaId,
        String titulo,
        LocalDate fechaSalida,
        List<String> actores,
        List<String> directores,
        String formato,
        String genero,
        String sinopsis,
        String condicion,
        String imagenChica,
        String imagenGrande,
        int stockAtPurchase,
        int cantidad,
        long precioUnitarioMinor,
        long descuentoUnitarioMinor,
        long subtotalMinor,
        Long descuentoTotalMinor
) {
    public PurchaseItemSnapshot(
            String detailId,
            Long peliculaId,
            String titulo,
            LocalDate fechaSalida,
            List<String> actores,
            List<String> directores,
            String formato,
            String genero,
            String sinopsis,
            String condicion,
            String imagenChica,
            String imagenGrande,
            int stockAtPurchase,
            int cantidad,
            long precioUnitarioMinor,
            long descuentoUnitarioMinor,
            long subtotalMinor) {
        this(detailId, peliculaId, titulo, fechaSalida, actores, directores, formato, genero,
                sinopsis, condicion, imagenChica, imagenGrande, stockAtPurchase, cantidad,
                precioUnitarioMinor, descuentoUnitarioMinor, subtotalMinor,
                Math.multiplyExact(descuentoUnitarioMinor, cantidad));
    }

    public PurchaseItemSnapshot {
        actores = actores == null ? List.of() : List.copyOf(actores);
        directores = directores == null ? List.of() : List.copyOf(directores);
        descuentoTotalMinor = descuentoTotalMinor == null
                ? Math.multiplyExact(descuentoUnitarioMinor, cantidad)
                : descuentoTotalMinor;
    }

    public long totalDiscountMinor() {
        return descuentoTotalMinor;
    }

    public long totalPriceMinor() {
        return Math.subtractExact(subtotalMinor, descuentoTotalMinor);
    }
}
