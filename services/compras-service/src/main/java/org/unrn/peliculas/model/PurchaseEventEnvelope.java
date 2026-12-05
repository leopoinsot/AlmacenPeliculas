package org.unrn.peliculas.model;

import java.time.Instant;

public record PurchaseEventEnvelope<T>(
        String eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String aggregateId,
        String correlationId,
        String causationId,
        T payload
) {
}
