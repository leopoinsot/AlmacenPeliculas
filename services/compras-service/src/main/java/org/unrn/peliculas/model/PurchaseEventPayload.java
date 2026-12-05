package org.unrn.peliculas.model;

import java.time.Instant;
import java.util.List;

public record PurchaseEventPayload(
        String compraId,
        String emailDestino,
        String nombreDestinatario,
        Instant fechaCompra,
        String moneda,
        long subtotalMinor,
        long descuentoAplicadoMinor,
        long totalFinalMinor,
        List<Item> items
) {
    public record Item(
            String tituloSnapshot,
            int cantidad,
            long precioUnitarioSnapshotMinor,
            long subtotalMinor
    ) {
    }
}
