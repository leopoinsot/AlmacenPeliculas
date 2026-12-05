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
import org.unrn.peliculas.service.PermanentProjectionEventException;
import org.unrn.peliculas.service.ProjectionEventProcessor;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoProjectionListenerTest {

    @Mock private ProjectionEventProcessor processor;
    @Mock private RabbitTemplate rabbitTemplate;
    @Mock private Channel channel;

    private CatalogoProjectionListener listener;

    @BeforeEach
    void setUp() {
        listener = new CatalogoProjectionListener(processor, rabbitTemplate);
        lenient().doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    @Test
    void procesaEventoValidoYConfirmaEntrega() throws IOException {
        listener.recibir(message(null), channel);

        verify(processor).procesar(any());
        verify(channel).basicAck(71L, false);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void enviaEventosPermanentesALaDlqConMetadatos() throws IOException {
        doThrow(new PermanentProjectionEventException("evento inválido"))
                .when(processor).procesar(any());

        listener.recibir(message(null), channel);

        ArgumentCaptor<Message> forwarded = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(CarritoRabbitConfiguration.DLX), eq(CarritoRabbitConfiguration.DLQ),
                forwarded.capture(), any(CorrelationData.class));
        assertThat(forwarded.getValue().getMessageProperties().getHeaders())
                .containsEntry("x-original-routing-key", "catalogo.pelicula.creada")
                .containsEntry("x-dead-letter-reason", "evento inválido");
        verify(channel).basicAck(71L, false);
    }

    @Test
    void programaReintentosYEnviaFallosDefinitivosALaDlq() throws IOException {
        doThrow(new IllegalStateException("db unavailable")).when(processor).procesar(any());

        listener.recibir(message(null), channel);
        ArgumentCaptor<Message> retry = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(CarritoRabbitConfiguration.RETRY_EXCHANGE),
                eq(CarritoRabbitConfiguration.RETRY_5S), retry.capture(), any(CorrelationData.class));
        assertThat(retry.getValue().getMessageProperties().getHeaders()).containsEntry("x-retry-count", 1);
        clearInvocations(rabbitTemplate);

        listener.recibir(message(1), channel);
        verify(rabbitTemplate).send(eq(CarritoRabbitConfiguration.RETRY_EXCHANGE),
                eq(CarritoRabbitConfiguration.RETRY_30S), any(Message.class), any(CorrelationData.class));
        clearInvocations(rabbitTemplate);

        listener.recibir(message(2), channel);
        listener.recibir(message(-1), channel);
        verify(rabbitTemplate, times(2)).send(eq(CarritoRabbitConfiguration.DLX),
                eq(CarritoRabbitConfiguration.DLQ), any(Message.class), any(CorrelationData.class));
        verify(channel, times(4)).basicAck(71L, false);
    }

    @Test
    void rechazaTransferenciasSinConfirmacionYNoConfirmaElMensajeOriginal() throws IOException {
        doThrow(new IllegalStateException("db unavailable")).when(processor).procesar(any());
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(false, "nack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> listener.recibir(message(null), channel))
                .isInstanceOf(IllegalStateException.class);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    private static Message message(Integer retryCount) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(71L);
        properties.setMessageId("catalog-event-71");
        properties.setReceivedRoutingKey("catalogo.pelicula.creada");
        if (retryCount != null) properties.setHeader("x-retry-count", retryCount);
        return new Message("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8), properties);
    }
}
