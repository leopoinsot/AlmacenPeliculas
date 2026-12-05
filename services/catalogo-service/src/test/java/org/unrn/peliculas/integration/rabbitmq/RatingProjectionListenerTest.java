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
import org.unrn.peliculas.service.PermanentRatingEventException;
import org.unrn.peliculas.service.RatingProjectionService;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RatingProjectionListenerTest {

    @Mock private RatingProjectionService processor;
    @Mock private RabbitTemplate rabbitTemplate;
    @Mock private Channel channel;
    private RatingProjectionListener listener;

    @BeforeEach
    void setUp() {
        listener = new RatingProjectionListener(processor, rabbitTemplate);
        lenient().doAnswer(invocation -> {
            ((CorrelationData) invocation.getArgument(3)).getFuture()
                    .complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    @Test
    void confirmaRatingValido() throws IOException {
        listener.recibir(message(null), channel);

        verify(processor).procesar(any());
        verify(channel).basicAck(81L, false);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void derivaEventosPermanentesALaDlq() throws IOException {
        doThrow(new PermanentRatingEventException("rating inválido")).when(processor).procesar(any());

        listener.recibir(message(null), channel);

        ArgumentCaptor<Message> forwarded = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(CatalogoRabbitConfiguration.DLX),
                eq(CatalogoRabbitConfiguration.RATING_DLQ), forwarded.capture(), any(CorrelationData.class));
        assertThat(forwarded.getValue().getMessageProperties().getHeaders())
                .containsEntry("x-dead-letter-reason", "rating inválido")
                .containsEntry("x-original-routing-key", "ratings.rating.creado");
        verify(channel).basicAck(81L, false);
    }

    @Test
    void reintentaLosDosPrimerosFallosYEnviaFallosPosterioresALaDlq() throws IOException {
        doThrow(new IllegalStateException("database down")).when(processor).procesar(any());

        listener.recibir(message(null), channel);
        ArgumentCaptor<Message> retry = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(""), eq(CatalogoRabbitConfiguration.RATING_RETRY_5S),
                retry.capture(), any(CorrelationData.class));
        assertThat(retry.getValue().getMessageProperties().getHeaders()).containsEntry("x-retry-count", 1);
        clearInvocations(rabbitTemplate);

        listener.recibir(message(1), channel);
        verify(rabbitTemplate).send(eq(""), eq(CatalogoRabbitConfiguration.RATING_RETRY_30S),
                any(Message.class), any(CorrelationData.class));
        clearInvocations(rabbitTemplate);

        listener.recibir(message(2), channel);
        listener.recibir(message(-1), channel);
        verify(rabbitTemplate, times(2)).send(eq(CatalogoRabbitConfiguration.DLX),
                eq(CatalogoRabbitConfiguration.RATING_DLQ), any(Message.class), any(CorrelationData.class));
        verify(channel, times(4)).basicAck(81L, false);
    }

    private static Message message(Integer retries) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(81L);
        properties.setMessageId("rating-event-81");
        properties.setReceivedRoutingKey("ratings.rating.creado");
        if (retries != null) properties.setHeader("x-retry-count", retries);
        return new Message("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8), properties);
    }
}
