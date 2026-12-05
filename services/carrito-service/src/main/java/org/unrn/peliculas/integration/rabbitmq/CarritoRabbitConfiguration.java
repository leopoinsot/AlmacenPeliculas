package org.unrn.peliculas.integration.rabbitmq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class CarritoRabbitConfiguration {

    public static final String MAIN_EXCHANGE = "almacen.eventos";
    public static final String RETRY_EXCHANGE = "almacen.eventos.retry";
    public static final String DLX = "almacen.eventos.dlx";
    public static final String MAIN_QUEUE = "carrito.catalogo.projection.q";
    public static final String DLQ = "carrito.catalogo.projection.dlq";
    public static final String RETRY_5S = "carrito.catalogo.projection.retry.5s";
    public static final String RETRY_30S = "carrito.catalogo.projection.retry.30s";
    public static final List<String> ROUTING_KEYS = List.of(
            "catalogo.pelicula.creada",
            "catalogo.pelicula.actualizada",
            "catalogo.pelicula.eliminada",
            "catalogo.stock.actualizado"
    );

    @Bean
    Declarables carritoCatalogoTopology() {
        TopicExchange mainExchange = new TopicExchange(MAIN_EXCHANGE, true, false);
        TopicExchange retryExchange = new TopicExchange(RETRY_EXCHANGE, true, false);
        TopicExchange deadLetterExchange = new TopicExchange(DLX, true, false);
        Queue mainQueue = QueueBuilder.durable(MAIN_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", DLQ)
                .build();
        Queue retry5s = retryQueue(RETRY_5S, 5_000);
        Queue retry30s = retryQueue(RETRY_30S, 30_000);
        Queue deadLetterQueue = QueueBuilder.durable(DLQ).build();

        List<Declarable> declarations = new ArrayList<>(List.of(
                mainExchange, retryExchange, deadLetterExchange,
                mainQueue, retry5s, retry30s, deadLetterQueue,
                BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(DLQ)
        ));
        for (String routingKey : ROUTING_KEYS) {
            declarations.add(BindingBuilder.bind(mainQueue).to(mainExchange).with(routingKey));
            declarations.add(BindingBuilder.bind(retry5s).to(retryExchange).with(routingKey));
            declarations.add(BindingBuilder.bind(retry30s).to(retryExchange).with(routingKey));
        }
        return new Declarables(declarations);
    }

    private static Queue retryQueue(String queueName, int ttl) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-message-ttl", ttl)
                .withArgument("x-dead-letter-exchange", MAIN_EXCHANGE)
                .build();
    }
}
