package org.unrn.peliculas.integration.rabbitmq;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.unrn.peliculas.service.PermanentRatingEventException;
import org.unrn.peliculas.service.RatingProjectionService;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class RatingProjectionListener {

    private static final Logger logger = LoggerFactory.getLogger(RatingProjectionListener.class);
    private static final int MAX_ATTEMPTS = 3;
    private final RatingProjectionService processor;
    private final RabbitTemplate rabbitTemplate;

    public RatingProjectionListener(RatingProjectionService processor, RabbitTemplate rabbitTemplate) {
        this.processor = processor;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = CatalogoRabbitConfiguration.RATING_QUEUE, ackMode = "MANUAL")
    public void recibir(Message message, Channel channel) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            processor.procesar(message.getBody());
            channel.basicAck(tag, false);
        } catch (PermanentRatingEventException permanent) {
            transfer(message, CatalogoRabbitConfiguration.DLX, CatalogoRabbitConfiguration.RATING_DLQ,
                    "x-dead-letter-reason", permanent.getMessage());
            channel.basicAck(tag, false);
        } catch (Exception transientFailure) {
            int retryCount = retryCount(message);
            if (retryCount < 0 || retryCount >= MAX_ATTEMPTS - 1) {
                transfer(message, CatalogoRabbitConfiguration.DLX, CatalogoRabbitConfiguration.RATING_DLQ,
                        "x-dead-letter-reason", "Se agotaron los tres intentos de procesamiento.");
            } else {
                String queue = retryCount == 0
                        ? CatalogoRabbitConfiguration.RATING_RETRY_5S
                        : CatalogoRabbitConfiguration.RATING_RETRY_30S;
                MessageProperties properties = copyProperties(message);
                properties.setHeader("x-retry-count", retryCount + 1);
                sendConfirmed("", queue, message, properties);
            }
            logger.warn("Falló la proyección de rating; mensaje transferido de forma confirmada", transientFailure);
            channel.basicAck(tag, false);
        }
    }

    private void transfer(
            Message original, String exchange, String routingKey, String header, String reason) {
        MessageProperties properties = copyProperties(original);
        properties.setHeader("x-original-routing-key",
                original.getMessageProperties().getReceivedRoutingKey());
        properties.setHeader(header, reason);
        sendConfirmed(exchange, routingKey, original, properties);
    }

    private void sendConfirmed(String exchange, String key, Message original, MessageProperties properties) {
        properties.setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        CorrelationData correlation = new CorrelationData(
                original.getMessageProperties().getMessageId() + "-" + key);
        rabbitTemplate.send(exchange, key, new Message(original.getBody(), properties), correlation);
        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.isAck() || correlation.getReturned() != null) {
                throw new IllegalStateException("RabbitMQ no confirmó/enrutó la transferencia.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrumpida la confirmación RabbitMQ.", exception);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException exception) {
            throw new IllegalStateException("No se confirmó la transferencia RabbitMQ.", exception);
        }
    }

    private static MessageProperties copyProperties(Message original) {
        MessageProperties copy = new MessageProperties();
        copy.getHeaders().putAll(original.getMessageProperties().getHeaders());
        copy.setMessageId(original.getMessageProperties().getMessageId());
        copy.setContentType(original.getMessageProperties().getContentType());
        return copy;
    }

    private static int retryCount(Message message) {
        Object value = message.getMessageProperties().getHeaders().get("x-retry-count");
        if (value == null) return 0;
        if (value instanceof Number number && number.intValue() >= 0) return number.intValue();
        return -1;
    }
}
