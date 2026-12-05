package org.unrn.peliculas.integration.rabbitmq;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RatingsRabbitConfiguration {

    @Bean
    Declarables ratingsExchange() {
        return new Declarables(new TopicExchange("almacen.eventos", true, false));
    }
}
