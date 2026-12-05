package org.unrn.peliculas.integration.rabbitmq;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.entity.RatingOutboxEvent;
import org.unrn.peliculas.repository.RatingOutboxRepository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
public class RatingOutboxPublisher {

    private static final Logger logger = LoggerFactory.getLogger(RatingOutboxPublisher.class);
    private final RatingOutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    public RatingOutboxPublisher(RatingOutboxRepository outboxRepository, RabbitTemplate rabbitTemplate) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${app.events.outbox-poll-delay-ms:1000}")
    @Transactional
    public void publishPending() {
        for (RatingOutboxEvent event : outboxRepository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                publish(event);
                event.published(Instant.now());
                outboxRepository.save(event);
            } catch (RuntimeException exception) {
                event.failed(exception.getMessage());
                outboxRepository.save(event);
                logger.error("Rating outbox {} remains pending", event.eventId(), exception);
                return;
            }
        }
    }

    private void publish(RatingOutboxEvent event) {
        MessageProperties properties = new MessageProperties();
        properties.setMessageId(event.eventId());
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        Message message = new Message(event.eventJson().getBytes(StandardCharsets.UTF_8), properties);
        CorrelationData correlation = new CorrelationData(event.eventId());
        rabbitTemplate.send("almacen.eventos", event.eventType(), message, correlation);
        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.isAck()) {
                throw new IllegalStateException("RabbitMQ rechazó el evento: " + confirm.getReason());
            }
            if (correlation.getReturned() != null) {
                throw new IllegalStateException("RabbitMQ no enrutó el evento: "
                        + correlation.getReturned().getReplyText());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la espera de confirmación de RabbitMQ", exception);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException exception) {
            throw new IllegalStateException("No se confirmó la publicación del evento de rating", exception);
        }
    }
}
