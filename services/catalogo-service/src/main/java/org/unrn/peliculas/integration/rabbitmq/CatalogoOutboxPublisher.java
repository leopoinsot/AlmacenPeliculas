package org.unrn.peliculas.integration.rabbitmq;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.repository.CatalogoOutboxRepository;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
public class CatalogoOutboxPublisher {

    private static final Logger logger = LoggerFactory.getLogger(CatalogoOutboxPublisher.class);
    private static final String EXCHANGE = "almacen.eventos";

    private final CatalogoOutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;
    private final long confirmTimeoutMillis;

    public CatalogoOutboxPublisher(
            CatalogoOutboxRepository outboxRepository,
            RabbitTemplate rabbitTemplate,
            @Value("${app.events.publisher-confirm-timeout-ms:5000}") long confirmTimeoutMillis) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.confirmTimeoutMillis = confirmTimeoutMillis;
    }

    @Scheduled(fixedDelayString = "${app.events.outbox-poll-delay-ms:1000}")
    @Transactional
    public void publicarSiguientePendiente() {
        try {
            publicarTransaccionalmente();
        } catch (RuntimeException exception) {
            logger.error("No se pudo publicar el siguiente evento de Catálogo; permanece pendiente", exception);
        }
    }

    public void publicarTransaccionalmente() {
        outboxRepository.findFirstByPublishedAtIsNullOrderByIdAsc().ifPresent(event -> {
            MessageProperties properties = new MessageProperties();
            properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            properties.setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT);
            properties.setMessageId(event.eventId());
            Message message = new Message(event.eventJson().getBytes(java.nio.charset.StandardCharsets.UTF_8), properties);
            CorrelationData correlation = new CorrelationData(event.eventId());
            rabbitTemplate.send(EXCHANGE, event.eventType(), message, correlation);
            try {
                CorrelationData.Confirm confirm = correlation.getFuture()
                        .get(confirmTimeoutMillis, TimeUnit.MILLISECONDS);
                if (!confirm.isAck()) {
                    throw new IllegalStateException("RabbitMQ rechazó el evento " + event.eventId()
                            + ": " + confirm.getReason());
                }
                if (correlation.getReturned() != null) {
                    throw new IllegalStateException("RabbitMQ no enrutó el evento " + event.eventId()
                            + ": " + correlation.getReturned().getReplyText());
                }
                event.marcarPublicado(Instant.now());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Se interrumpió la espera de confirmación de RabbitMQ", exception);
            } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException exception) {
                throw new IllegalStateException("No se confirmó la publicación del evento " + event.eventId(), exception);
            }
        });
    }
}
