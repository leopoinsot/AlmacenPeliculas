package org.unrn.peliculas.integration.rabbitmq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.unrn.peliculas.model.PurchaseOutboxEvent;
import org.unrn.peliculas.repository.PurchaseOutboxRepository;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurchaseOutboxPublisherTest {

    @Mock
    private PurchaseOutboxRepository repository;
    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void publicaYMarcaEventosConfirmados() throws Exception {
        PurchaseOutboxEvent event = event("event-1");
        when(repository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).send(eq("almacen.eventos"), eq("compras.compra.realizada"),
                any(Message.class), any(CorrelationData.class));

        new PurchaseOutboxPublisher(repository, rabbitTemplate).publishPending();

        assertThat(event.publishedAt()).isNotNull();
        assertThat(event.attempts()).isZero();
        verify(repository).save(event);
        verify(rabbitTemplate).send(eq("almacen.eventos"), eq("compras.compra.realizada"),
                any(Message.class), any(CorrelationData.class));
    }

    @Test
    void marcaErrorYDetieneLoteCuandoRabbitRechazaElEvento() {
        PurchaseOutboxEvent failed = event("event-failed");
        PurchaseOutboxEvent later = event("event-later");
        when(repository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(failed, later));
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            correlation.getFuture().complete(new CorrelationData.Confirm(false, "nack"));
            return null;
        }).when(rabbitTemplate).send(any(), any(), any(Message.class), any(CorrelationData.class));

        new PurchaseOutboxPublisher(repository, rabbitTemplate).publishPending();

        assertThat(failed.attempts()).isEqualTo(1);
        assertThat(failed.lastError()).contains("RabbitMQ rechazó el evento: nack");
        assertThat(failed.publishedAt()).isNull();
        assertThat(later.attempts()).isZero();
        verify(repository).save(failed);
        verify(repository, never()).save(later);
    }

    @Test
    void noHaceNadaCuandoElOutboxEstaVacio() {
        when(repository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of());

        new PurchaseOutboxPublisher(repository, rabbitTemplate).publishPending();

        verify(repository, never()).save(any());
        verify(rabbitTemplate, never()).send(any(), any(), any(Message.class), any(CorrelationData.class));
    }

    private static PurchaseOutboxEvent event(String id) {
        return new PurchaseOutboxEvent(id, "compras.compra.realizada", "purchase-" + id,
                "{\"event\":\"purchase\"}", Instant.now());
    }
}
