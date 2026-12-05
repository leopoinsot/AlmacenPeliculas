package org.unrn.peliculas.model.event;

import java.time.Instant;
import java.util.List;

public record PurchaseNotification(
        String eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String aggregateId,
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
    public PurchaseNotification {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public record Item(String tituloSnapshot, int cantidad, long precioUnitarioSnapshotMinor, long subtotalMinor) {
    }
}
