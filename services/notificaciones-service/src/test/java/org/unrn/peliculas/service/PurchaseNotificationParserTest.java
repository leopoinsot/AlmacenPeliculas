package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PurchaseNotificationParserTest {

    private final PurchaseNotificationParser parser = new PurchaseNotificationParser(JsonMapper.builder().build());

    @Test
    void parseaEventoConfirmadoYValidaLosTotales() {
        var notification = parser.parse(event().getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertThat(notification.compraId()).isEqualTo("purchase-1");
        assertThat(notification.emailDestino()).isEqualTo("customer@example.test");
        assertThat(notification.items()).hasSize(1);
        assertThat(notification.subtotalMinor()).isEqualTo(5000);
        assertThat(notification.descuentoAplicadoMinor()).isEqualTo(500);
        assertThat(notification.totalFinalMinor()).isEqualTo(4500);
    }

    @Test
    void rechazaDatosPersonalesIncompletosOTotalesInconsistentes() {
        assertThatThrownBy(() -> parser.parse(event().replace(
                "\"emailDestino\":\"customer@example.test\",", "\"emailDestino\":\"\",")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentPurchaseEventException.class);
        assertThatThrownBy(() -> parser.parse(event().replace(
                "\"totalFinalMinor\":4500", "\"totalFinalMinor\":4400")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentPurchaseEventException.class);
    }

    @Test
    void rechazaEnvelopesItemsImportesYFechasInvalidos() {
        assertRejected("{");
        assertRejected(event().replace("\"eventType\":\"compras.compra.realizada\"",
                "\"eventType\":\"compras.compra.cancelada\""));
        assertRejected(event().replace("\"eventVersion\":1", "\"eventVersion\":2"));
        assertRejected(event().replace("\"eventId\":\"event-1\"", "\"eventId\":\" \""));
        assertRejected(event().replace("\"occurredAt\":\"2026-12-02T00:00:00Z\"", "\"occurredAt\":\"yesterday\""));
        assertRejected(event().replace("\"fechaCompra\":\"2026-12-02T00:00:00Z\"", "\"fechaCompra\":\"yesterday\""));
        assertRejected(event().replace("\"items\":[", "\"items\":[]"));
        assertRejected(event().replace("\"cantidad\":2", "\"cantidad\":0"));
        assertRejected(event().replace("\"precioUnitarioSnapshotMinor\":2500", "\"precioUnitarioSnapshotMinor\":-1"));
        assertRejected(event().replace("\"subtotalMinor\":5000", "\"subtotalMinor\":-1"));
        assertRejected(event().replace("\"cantidad\":2", "\"cantidad\":\"two\""));
        assertRejected(event().replace("\"tituloSnapshot\":\"Film\"", "\"tituloSnapshot\":\" \""));
    }

    private void assertRejected(String input) {
        assertThatThrownBy(() -> parser.parse(input.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentPurchaseEventException.class);
    }

    private static String event() {
        return """
                {
                  "eventId":"event-1",
                  "eventType":"compras.compra.realizada",
                  "eventVersion":1,
                  "occurredAt":"2026-12-02T00:00:00Z",
                  "aggregateId":"purchase-1",
                  "correlationId":"checkout-1",
                  "causationId":null,
                  "payload":{
                    "compraId":"purchase-1",
                    "emailDestino":"customer@example.test",
                    "nombreDestinatario":"Ana",
                    "fechaCompra":"2026-12-02T00:00:00Z",
                    "moneda":"ARS",
                    "subtotalMinor":5000,
                    "descuentoAplicadoMinor":500,
                    "totalFinalMinor":4500,
                    "items":[{"tituloSnapshot":"Film","cantidad":2,
                      "precioUnitarioSnapshotMinor":2500,"subtotalMinor":5000}]
                  }
                }
                """;
    }
}
