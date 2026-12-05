package org.unrn.peliculas.integration.rabbitmq;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.unrn.peliculas.service.PermanentProjectionEventException;
import org.unrn.peliculas.service.ProjectionEventProcessor;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class CatalogoProjectionListener {

    private static final Logger logger = LoggerFactory.getLogger(CatalogoProjectionListener.class);
    private static final int MAX_TOTAL_ATTEMPTS = 3;
    private final ProjectionEventProcessor eventProcessor;
    private final RabbitTemplate rabbitTemplate;

    public CatalogoProjectionListener(
            ProjectionEventProcessor eventProcessor,
            RabbitTemplate rabbitTemplate) {
        this.eventProcessor = eventProcessor;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = CarritoRabbitConfiguration.MAIN_QUEUE, ackMode = "MANUAL")
    public void recibir(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            eventProcessor.procesar(message.getBody());
            channel.basicAck(deliveryTag, false);
        } catch (PermanentProjectionEventException exception) {
            logger.warn("Evento de Catálogo inválido; se deriva a DLQ: {}", exception.getMessage());
            publicarTransferencia(message, CarritoRabbitConfiguration.DLQ,
                    "x-dead-letter-reason", exception.getMessage());
            channel.basicAck(deliveryTag, false);
        } catch (Exception exception) {
            int retryCount = retryCount(message);
            if (retryCount < 0 || retryCount >= MAX_TOTAL_ATTEMPTS - 1) {
                publicarTransferencia(message, CarritoRabbitConfiguration.DLQ,
                        "x-dead-letter-reason", "Se agotaron los tres intentos de procesamiento.");
            } else {
                String retryQueue = retryCount == 0
                        ? CarritoRabbitConfiguration.RETRY_5S
                        : CarritoRabbitConfiguration.RETRY_30S;
                publicarReintento(message, retryQueue, retryCount + 1);
            }
            channel.basicAck(deliveryTag, false);
        }
    }

    private void publicarReintento(Message original, String retryQueue, int retryCount) {
        MessageProperties properties = copiaPropiedades(original);
        properties.setHeader("x-retry-count", retryCount);
        enviarConfirmado(retryQueue, original, properties);
    }

    private void publicarTransferencia(
            Message original,
            String routingKey,
            String headerName,
            String reason) {
        MessageProperties properties = copiaPropiedades(original);
        properties.setHeader("x-original-routing-key",
                original.getMessageProperties().getReceivedRoutingKey());
        properties.setHeader(headerName, reason);
        enviarConfirmado(routingKey, original, properties, CarritoRabbitConfiguration.DLX);
    }

    private void enviarConfirmado(String routingKey, Message original, MessageProperties properties) {
        enviarConfirmado(routingKey, original, properties, CarritoRabbitConfiguration.RETRY_EXCHANGE);
    }

    private void enviarConfirmado(
            String routingKey,
            Message original,
            MessageProperties properties,
            String exchange) {
        properties.setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        Message copy = new Message(original.getBody(), properties);
        String messageId = original.getMessageProperties().getMessageId();
        CorrelationData correlation = new CorrelationData(messageId == null
                ? java.util.UUID.randomUUID().toString()
                : messageId + "-" + routingKey);
        rabbitTemplate.send(exchange, routingKey, copy, correlation);
        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.isAck()) {
                throw new IllegalStateException("RabbitMQ rechazó el traslado del mensaje: " + confirm.getReason());
            }
            if (correlation.getReturned() != null) {
                throw new IllegalStateException("RabbitMQ no enrutó el mensaje: "
                        + correlation.getReturned().getReplyText());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la espera de confirmación de RabbitMQ", exception);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException exception) {
            throw new IllegalStateException("No se confirmó el traslado del mensaje", exception);
        }
    }

    private static MessageProperties copiaPropiedades(Message message) {
        MessageProperties properties = new MessageProperties();
        properties.getHeaders().putAll(message.getMessageProperties().getHeaders());
        properties.setMessageId(message.getMessageProperties().getMessageId());
        properties.setContentType(message.getMessageProperties().getContentType());
        return properties;
    }

    private static int retryCount(Message message) {
        Object value = message.getMessageProperties().getHeaders().get("x-retry-count");
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            int count = number.intValue();
            return count >= 0 ? count : -1;
        }
        return -1;
    }
}
