package org.unrn.peliculas.model.event;

import java.time.Instant;

public record CatalogoEventEnvelope<T>(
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
