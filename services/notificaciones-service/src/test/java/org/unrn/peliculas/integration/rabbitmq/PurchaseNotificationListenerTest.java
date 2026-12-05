package org.unrn.peliculas.integration.rabbitmq;

import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.unrn.peliculas.model.event.PurchaseNotification;
import org.unrn.peliculas.service.PermanentPurchaseEventException;
import org.unrn.peliculas.service.PurchaseNotificationParser;
import org.unrn.peliculas.service.PurchaseNotificationService;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PurchaseNotificationListenerTest {

    @Mock private PurchaseNotificationParser parser;
    @Mock private PurchaseNotificationService notificationService;
    @Mock private RabbitTemplate rabbitTemplate;
    @Mock private Channel channel;

    private PurchaseNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new PurchaseNotificationListener(parser, notificationService, rabbitTemplate);
        lenient().doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    @Test
    void procesaCorrectamenteYConfirmaElMensajeOriginal() throws IOException {
        Message message = message(null);
        when(parser.parse(any())).thenReturn(event());

        listener.recibir(message, channel);

        verify(notificationService).enviarComprobante(event());
        verify(channel).basicAck(41L, false);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void derivaEventosInvalidosALaColaDeMensajesMuertos() throws IOException {
        Message message = message(null);
        when(parser.parse(any())).thenThrow(new PermanentPurchaseEventException("evento inválido"));

        listener.recibir(message, channel);

        ArgumentCaptor<Message> forwarded = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(NotificacionesRabbitConfiguration.DLX),
                eq(NotificacionesRabbitConfiguration.DLQ), forwarded.capture(), any(CorrelationData.class));
        assertThat(forwarded.getValue().getMessageProperties().getHeaders())
                .containsEntry("x-original-routing-key", "purchase.created")
                .containsEntry("x-dead-letter-reason", "evento inválido");
        verify(channel).basicAck(41L, false);
    }

    @Test
    void reintentaFallosTemporalesEnLaPrimeraColaConPropiedadesPersistentes() throws IOException {
        Message message = message(null);
        when(parser.parse(any())).thenReturn(event());
        doThrow(new IllegalStateException("mail down")).when(notificationService).enviarComprobante(any());

        listener.recibir(message, channel);

        ArgumentCaptor<Message> forwarded = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(""), eq(NotificacionesRabbitConfiguration.RETRY_5S),
                forwarded.capture(), any(CorrelationData.class));
        assertThat(forwarded.getValue().getMessageProperties().getHeaders()).containsEntry("x-retry-count", 1);
        assertThat(forwarded.getValue().getMessageProperties().getDeliveryMode().toString()).isEqualTo("PERSISTENT");
        verify(channel).basicAck(41L, false);
    }

    @Test
    void reintentaEnSegundaColaYDerivaAlAgotarseLosIntentosOContadorInvalido() throws IOException {
        when(parser.parse(any())).thenReturn(event());
        doThrow(new IllegalStateException("mail down")).when(notificationService).enviarComprobante(any());

        listener.recibir(message(1), channel);
        verify(rabbitTemplate).send(eq(""), eq(NotificacionesRabbitConfiguration.RETRY_30S),
                any(Message.class), any(CorrelationData.class));
        clearInvocations(rabbitTemplate);

        listener.recibir(message(2), channel);
        listener.recibir(message(-1), channel);
        verify(rabbitTemplate, times(2)).send(eq(NotificacionesRabbitConfiguration.DLX),
                eq(NotificacionesRabbitConfiguration.DLQ), any(Message.class), any(CorrelationData.class));
        verify(channel, times(3)).basicAck(41L, false);
    }

    private static Message message(Integer retryCount) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(41L);
        properties.setMessageId("message-41");
        properties.setReceivedRoutingKey("purchase.created");
        if (retryCount != null) properties.setHeader("x-retry-count", retryCount);
        return new Message("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8), properties);
    }

    private static PurchaseNotification event() {
        return new PurchaseNotification("event-1", "compras.compra.realizada", 1,
                java.time.Instant.parse("2026-12-02T00:00:00Z"), "purchase-1", "purchase-1",
                "customer@example.test", "Ana", java.time.Instant.parse("2026-12-02T00:00:00Z"),
                "ARS", 5000, 500, 4500,
                List.of(new PurchaseNotification.Item("Film", 2, 2500, 5000)));
    }
}
