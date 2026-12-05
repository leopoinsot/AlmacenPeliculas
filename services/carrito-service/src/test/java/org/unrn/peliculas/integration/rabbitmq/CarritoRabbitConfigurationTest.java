package org.unrn.peliculas.integration.rabbitmq;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;

import static org.assertj.core.api.Assertions.assertThat;

class CarritoRabbitConfigurationTest {

    @Test
    void declaraColasDurablesConBindingsYDeadLetteringEsperados() {
        Declarables declarations = new CarritoRabbitConfiguration().carritoCatalogoTopology();

        Queue mainQueue = queue(declarations, CarritoRabbitConfiguration.MAIN_QUEUE);
        Queue retry5s = queue(declarations, CarritoRabbitConfiguration.RETRY_5S);
        Queue retry30s = queue(declarations, CarritoRabbitConfiguration.RETRY_30S);
        Queue dlq = queue(declarations, CarritoRabbitConfiguration.DLQ);

        assertThat(mainQueue.isDurable()).isTrue();
        assertThat(mainQueue.getArguments())
                .containsEntry("x-dead-letter-exchange", CarritoRabbitConfiguration.DLX)
                .containsEntry("x-dead-letter-routing-key", CarritoRabbitConfiguration.DLQ);
        assertThat(retry5s.getArguments())
                .containsEntry("x-message-ttl", 5_000)
                .containsEntry("x-dead-letter-exchange", CarritoRabbitConfiguration.MAIN_EXCHANGE)
                .doesNotContainKey("x-dead-letter-routing-key");
        assertThat(retry30s.getArguments())
                .containsEntry("x-message-ttl", 30_000)
                .doesNotContainKey("x-dead-letter-routing-key");
        assertThat(dlq.isDurable()).isTrue();
        assertThat(declarations.getDeclarables().stream()
                .filter(Binding.class::isInstance)
                .map(Binding.class::cast)
                .filter(binding -> binding.getDestination().equals(CarritoRabbitConfiguration.MAIN_QUEUE))
                .map(Binding::getRoutingKey))
                .containsExactlyInAnyOrderElementsOf(CarritoRabbitConfiguration.ROUTING_KEYS);
    }

    private static Queue queue(Declarables declarables, String name) {
        return declarables.getDeclarables().stream()
                .filter(Queue.class::isInstance)
                .map(Queue.class::cast)
                .filter(queue -> queue.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
