package org.unrn.peliculas.service;

import org.springframework.stereotype.Component;
import org.unrn.peliculas.model.event.PurchaseNotification;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class PurchaseNotificationParser {

    private final ObjectMapper objectMapper;

    public PurchaseNotificationParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public PurchaseNotification parse(byte[] body) {
        JsonNode event;
        try {
            event = objectMapper.readTree(body);
        } catch (JacksonException exception) {
            throw new PermanentPurchaseEventException("El evento no contiene JSON válido.");
        }
        if (!"compras.compra.realizada".equals(text(event, "eventType"))
                || integer(event, "eventVersion") != 1) {
            throw new PermanentPurchaseEventException("Tipo o versión de evento no soportados.");
        }
        JsonNode payload = event.get("payload");
        if (payload == null || !payload.isObject()) {
            throw new PermanentPurchaseEventException("El evento no contiene un payload válido.");
        }
        String compraId = text(payload, "compraId");
        String email = text(payload, "emailDestino");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new PermanentPurchaseEventException("El email destino no tiene un formato válido.");
        }
        String name = text(payload, "nombreDestinatario");
        String currency = text(payload, "moneda");
        JsonNode itemsNode = payload.get("items");
        if (itemsNode == null || !itemsNode.isArray() || itemsNode.isEmpty()) {
            throw new PermanentPurchaseEventException("El comprobante no contiene ítems.");
        }
        List<PurchaseNotification.Item> items = new ArrayList<>();
        for (JsonNode item : itemsNode) {
            long quantity = integer(item, "cantidad");
            long unit = integer(item, "precioUnitarioSnapshotMinor");
            long subtotal = integer(item, "subtotalMinor");
            if (quantity <= 0 || unit < 0 || subtotal < 0) {
                throw new PermanentPurchaseEventException("Los importes del comprobante son inválidos.");
            }
            items.add(new PurchaseNotification.Item(
                    text(item, "tituloSnapshot"), Math.toIntExact(quantity), unit, subtotal));
        }
        long subtotal = integer(payload, "subtotalMinor");
        long discount = integer(payload, "descuentoAplicadoMinor");
        long total = integer(payload, "totalFinalMinor");
        if (subtotal < 0 || discount < 0 || total < 0 || Math.addExact(total, discount) != subtotal) {
            throw new PermanentPurchaseEventException("Los totales del comprobante no son consistentes.");
        }
        return new PurchaseNotification(
                text(event, "eventId"), text(event, "eventType"), 1,
                instant(event, "occurredAt"), text(event, "aggregateId"),
                compraId, email, name, instant(payload, "fechaCompra"), currency,
                subtotal, discount, total, items);
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || !value.isString() || value.asString().isBlank()) {
            throw new PermanentPurchaseEventException("Campo requerido inválido: " + field);
        }
        return value.asString();
    }

    private static long integer(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new PermanentPurchaseEventException("Campo numérico inválido: " + field);
        }
        return value.asLong();
    }

    private static Instant instant(JsonNode node, String field) {
        try {
            return Instant.parse(text(node, field));
        } catch (RuntimeException exception) {
            throw new PermanentPurchaseEventException("Timestamp inválido: " + field);
        }
    }
}
