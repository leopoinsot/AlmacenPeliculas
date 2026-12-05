package org.unrn.peliculas.integration.rabbitmq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.unrn.peliculas.model.entity.RatingOutboxEvent;
import org.unrn.peliculas.repository.RatingOutboxRepository;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RatingOutboxPublisherTest {

    @Mock private RatingOutboxRepository repository;
    @Mock private RabbitTemplate rabbitTemplate;

    @Test
    void publicaPendientesYMarcaElEventoPublicadoAlRecibirAck() {
        RatingOutboxEvent event = event();
        when(repository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        new RatingOutboxPublisher(repository, rabbitTemplate).publishPending();

        ArgumentCaptor<Message> message = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq("almacen.eventos"), eq("ratings.rating.creado"),
                message.capture(), any(CorrelationData.class));
        assertThat(message.getValue().getMessageProperties().getMessageId()).isEqualTo("event-1");
        assertThat(message.getValue().getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(event.publishedAt()).isNotNull();
        verify(repository).save(event);
    }

    @Test
    void conservaPendienteSiRabbitNackeaYGuardaElError() {
        RatingOutboxEvent event = event();
        when(repository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(false, "nack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        new RatingOutboxPublisher(repository, rabbitTemplate).publishPending();

        assertThat(event.publishedAt()).isNull();
        verify(repository).save(event);
    }

    @Test
    void noPublicaCuandoNoHayPendientes() {
        when(repository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of());

        new RatingOutboxPublisher(repository, rabbitTemplate).publishPending();

        verifyNoInteractions(rabbitTemplate);
        verify(repository, never()).save(any());
    }

    private static RatingOutboxEvent event() {
        return new RatingOutboxEvent("event-1", "ratings.rating.creado", "rating-1", "{}", Instant.now());
    }
}
