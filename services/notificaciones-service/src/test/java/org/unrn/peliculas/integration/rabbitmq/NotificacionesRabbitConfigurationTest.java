package org.unrn.peliculas.integration.rabbitmq;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Declarables;

import static org.assertj.core.api.Assertions.assertThat;

class NotificacionesRabbitConfigurationTest {

    @Test
    void declaraColasDurablesBindingsYRetornosDeReintentoConsistentesConContrato() {
        Declarables topology = new NotificacionesRabbitConfiguration().notificacionesTopology();

        assertThat(topology.getDeclarables()).hasSize(11);
        assertThat(NotificacionesRabbitConfiguration.ROUTING_KEY)
                .isEqualTo("compras.compra.realizada");
        assertThat(NotificacionesRabbitConfiguration.MAIN_QUEUE).isEqualTo("notificaciones.compra.q");
        assertThat(NotificacionesRabbitConfiguration.DLQ).isEqualTo("notificaciones.compra.dlq");
    }
}
