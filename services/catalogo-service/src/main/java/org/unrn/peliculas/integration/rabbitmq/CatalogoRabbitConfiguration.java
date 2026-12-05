package org.unrn.peliculas.integration.rabbitmq;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogoRabbitConfiguration {

    public static final String MAIN_EXCHANGE = "almacen.eventos";
    public static final String RETRY_EXCHANGE = "almacen.eventos.retry";
    public static final String DLX = "almacen.eventos.dlx";
    public static final String RATING_QUEUE = "catalogo.rating.promedio.q";
    public static final String RATING_DLQ = "catalogo.rating.promedio.dlq";
    public static final String RATING_RETRY_5S = "catalogo.rating.promedio.retry.5s";
    public static final String RATING_RETRY_30S = "catalogo.rating.promedio.retry.30s";
    public static final String RATING_ROUTING_KEY = "ratings.rating.creado";

    @Bean
    Declarables catalogoEventExchange() {
        TopicExchange main = new TopicExchange(MAIN_EXCHANGE, true, false);
        TopicExchange retry = new TopicExchange(RETRY_EXCHANGE, true, false);
        TopicExchange dlx = new TopicExchange(DLX, true, false);
        Queue mainQueue = QueueBuilder.durable(RATING_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", RATING_DLQ)
                .build();
        Queue retry5s = retryQueue(RATING_RETRY_5S, 5_000);
        Queue retry30s = retryQueue(RATING_RETRY_30S, 30_000);
        Queue dlq = QueueBuilder.durable(RATING_DLQ).build();
        return new Declarables(
                main, retry, dlx, mainQueue, retry5s, retry30s, dlq,
                BindingBuilder.bind(mainQueue).to(main).with(RATING_ROUTING_KEY),
                BindingBuilder.bind(retry5s).to(retry).with(RATING_ROUTING_KEY),
                BindingBuilder.bind(retry30s).to(retry).with(RATING_ROUTING_KEY),
                BindingBuilder.bind(dlq).to(dlx).with(RATING_DLQ));
    }

    private static Queue retryQueue(String name, int ttl) {
        return QueueBuilder.durable(name)
                .withArgument("x-message-ttl", ttl)
                .withArgument("x-dead-letter-exchange", MAIN_EXCHANGE)
                .build();
    }
}
