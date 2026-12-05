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
import org.unrn.peliculas.model.PurchaseOutboxEvent;
import org.unrn.peliculas.repository.PurchaseOutboxRepository;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
public class PurchaseOutboxPublisher {

    private static final Logger logger = LoggerFactory.getLogger(PurchaseOutboxPublisher.class);
    private final PurchaseOutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    public PurchaseOutboxPublisher(
            PurchaseOutboxRepository outboxRepository,
            RabbitTemplate rabbitTemplate) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${app.events.outbox-poll-delay-ms:1000}")
    @Transactional(transactionManager = "mongoTransactionManager")
    public void publishPending() {
        for (PurchaseOutboxEvent event : outboxRepository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                publish(event);
                event.markPublished(Instant.now());
                outboxRepository.save(event);
            } catch (RuntimeException exception) {
                event.markFailed(exception.getMessage());
                outboxRepository.save(event);
                logger.error("Outbox event {} remains pending for retry", event.eventId(), exception);
                return;
            }
        }
    }

    private void publish(PurchaseOutboxEvent event) {
        MessageProperties properties = new MessageProperties();
        properties.setMessageId(event.eventId());
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        Message message = new Message(
                event.eventJson().getBytes(java.nio.charset.StandardCharsets.UTF_8), properties);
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
            throw new IllegalStateException("No se confirmó la publicación del evento de compra", exception);
        }
    }
}
