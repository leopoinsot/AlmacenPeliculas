package org.unrn.peliculas.integration.rabbitmq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.unrn.peliculas.model.entity.CatalogoOutboxEvent;
import org.unrn.peliculas.repository.CatalogoOutboxRepository;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoOutboxPublisherTest {

    @Mock private CatalogoOutboxRepository repository;
    @Mock private RabbitTemplate rabbitTemplate;

    @Test
    void publicaPendienteYMarcaElOutboxTrasUnAck() throws Exception {
        CatalogoOutboxEvent event = event();
        when(repository.findFirstByPublishedAtIsNullOrderByIdAsc()).thenReturn(Optional.of(event));
        doAnswer(invocation -> {
            ((CorrelationData) invocation.getArgument(3)).getFuture()
                    .complete(new CorrelationData.Confirm(true, "ack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        new CatalogoOutboxPublisher(repository, rabbitTemplate, 100).publicarTransaccionalmente();

        verify(rabbitTemplate).send(eq("almacen.eventos"), eq("catalogo.pelicula.creada"),
                any(Message.class), any(CorrelationData.class));
        assertThat(publishedAt(event)).isNotNull();
    }

    @Test
    void dejaPendienteElEventoCuandoRabbitNackea() throws Exception {
        CatalogoOutboxEvent event = event();
        when(repository.findFirstByPublishedAtIsNullOrderByIdAsc()).thenReturn(Optional.of(event));
        nack();

        assertThat(org.assertj.core.api.Assertions.catchThrowable(
                () -> new CatalogoOutboxPublisher(repository, rabbitTemplate, 100).publicarTransaccionalmente()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(publishedAt(event)).isNull();
    }

    @Test
    void trabajoProgramadoContieneErroresYNoHaceNadaSinPendientes() {
        CatalogoOutboxPublisher publisher = new CatalogoOutboxPublisher(repository, rabbitTemplate, 100);
        when(repository.findFirstByPublishedAtIsNullOrderByIdAsc()).thenReturn(Optional.empty());

        publisher.publicarSiguientePendiente();

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void trabajoProgramadoContieneUnNackDeRabbit() {
        when(repository.findFirstByPublishedAtIsNullOrderByIdAsc()).thenReturn(Optional.of(event()));
        nack();

        new CatalogoOutboxPublisher(repository, rabbitTemplate, 100).publicarSiguientePendiente();

        verify(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    private void nack() {
        doAnswer(invocation -> {
            ((CorrelationData) invocation.getArgument(3)).getFuture()
                    .complete(new CorrelationData.Confirm(false, "nack"));
            return null;
        }).when(rabbitTemplate).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    private static Instant publishedAt(CatalogoOutboxEvent event) throws Exception {
        var field = CatalogoOutboxEvent.class.getDeclaredField("publishedAt");
        field.setAccessible(true);
        return (Instant) field.get(event);
    }

    private static CatalogoOutboxEvent event() {
        return new CatalogoOutboxEvent("event-1", "catalogo.pelicula.creada", "7", 1, "{}");
    }
}
