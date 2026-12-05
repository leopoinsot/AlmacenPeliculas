package org.unrn.peliculas.integration.rabbitmq;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificacionesRabbitConfiguration {

    public static final String MAIN_EXCHANGE = "almacen.eventos";
    public static final String RETRY_EXCHANGE = "almacen.eventos.retry";
    public static final String DLX = "almacen.eventos.dlx";
    public static final String ROUTING_KEY = "compras.compra.realizada";
    public static final String MAIN_QUEUE = "notificaciones.compra.q";
    public static final String DLQ = "notificaciones.compra.dlq";
    public static final String RETRY_5S = "notificaciones.compra.retry.5s";
    public static final String RETRY_30S = "notificaciones.compra.retry.30s";

    @Bean
    Declarables notificacionesTopology() {
        TopicExchange main = new TopicExchange(MAIN_EXCHANGE, true, false);
        TopicExchange retry = new TopicExchange(RETRY_EXCHANGE, true, false);
        TopicExchange dlx = new TopicExchange(DLX, true, false);
        Queue mainQueue = QueueBuilder.durable(MAIN_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", DLQ)
                .build();
        Queue retry5s = retryQueue(RETRY_5S, 5_000);
        Queue retry30s = retryQueue(RETRY_30S, 30_000);
        Queue dlq = QueueBuilder.durable(DLQ).build();
        return new Declarables(
                main, retry, dlx, mainQueue, retry5s, retry30s, dlq,
                BindingBuilder.bind(mainQueue).to(main).with(ROUTING_KEY),
                BindingBuilder.bind(retry5s).to(retry).with(ROUTING_KEY),
                BindingBuilder.bind(retry30s).to(retry).with(ROUTING_KEY),
                BindingBuilder.bind(dlq).to(dlx).with(DLQ));
    }

    private static Queue retryQueue(String name, int ttl) {
        return QueueBuilder.durable(name)
                .withArgument("x-message-ttl", ttl)
                .withArgument("x-dead-letter-exchange", MAIN_EXCHANGE)
                .build();
    }
}
