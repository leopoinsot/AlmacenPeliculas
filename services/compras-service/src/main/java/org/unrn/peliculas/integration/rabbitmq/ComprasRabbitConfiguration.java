package org.unrn.peliculas.integration.rabbitmq;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ComprasRabbitConfiguration {

    @Bean
    Declarables comprasEventExchange() {
        return new Declarables(new TopicExchange("almacen.eventos", true, false));
    }
}
