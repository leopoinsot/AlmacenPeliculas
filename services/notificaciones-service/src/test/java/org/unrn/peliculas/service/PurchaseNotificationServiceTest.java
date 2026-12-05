package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.unrn.peliculas.model.entity.NotificationDelivery;
import org.unrn.peliculas.model.event.PurchaseNotification;
import org.unrn.peliculas.repository.NotificationDeliveryRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurchaseNotificationServiceTest {

    @Mock
    private NotificationDeliveryRepository deliveryRepository;
    @Mock
    private JavaMailSender mailSender;

    @Test
    void enviaComprobanteYRegistraLaEntregaPorCompra() {
        when(deliveryRepository.findLockedByCompraId("purchase-1")).thenReturn(Optional.empty());
        when(deliveryRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        PurchaseNotificationService service =
                new PurchaseNotificationService(deliveryRepository, mailSender, "no-reply@example.test");

        service.enviarComprobante(notification());

        verify(mailSender).send(any(SimpleMailMessage.class));
        ArgumentCaptor<NotificationDelivery> delivery = ArgumentCaptor.forClass(NotificationDelivery.class);
        verify(deliveryRepository).save(delivery.capture());
        assertThat(delivery.getValue().deliveredAt()).isNotNull();
        assertThat(delivery.getValue().compraId()).isEqualTo("purchase-1");
    }

    @Test
    void noReenviaUnaCompraYaEntregada() {
        NotificationDelivery delivered = new NotificationDelivery("purchase-1", "event-1");
        delivered.markDelivered(Instant.now());
        when(deliveryRepository.findLockedByCompraId("purchase-1")).thenReturn(Optional.of(delivered));
        PurchaseNotificationService service =
                new PurchaseNotificationService(deliveryRepository, mailSender, "no-reply@example.test");

        service.enviarComprobante(notification());

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        verify(deliveryRepository, never()).save(any());
    }

    private static PurchaseNotification notification() {
        return new PurchaseNotification("event-1", "compras.compra.realizada", 1,
                Instant.parse("2026-12-02T00:00:00Z"), "purchase-1", "purchase-1",
                "customer@example.test", "Ana", Instant.parse("2026-12-02T00:00:00Z"),
                "ARS", 5000, 500, 4500,
                List.of(new PurchaseNotification.Item("Film", 2, 2500, 5000)));
    }
}
