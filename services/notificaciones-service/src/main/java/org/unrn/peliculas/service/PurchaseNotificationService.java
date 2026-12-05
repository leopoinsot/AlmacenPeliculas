package org.unrn.peliculas.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.entity.NotificationDelivery;
import org.unrn.peliculas.model.event.PurchaseNotification;
import org.unrn.peliculas.repository.NotificationDeliveryRepository;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class PurchaseNotificationService {

    private final NotificationDeliveryRepository deliveryRepository;
    private final JavaMailSender mailSender;
    private final String sender;

    public PurchaseNotificationService(
            NotificationDeliveryRepository deliveryRepository,
            JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@almacen.local}") String sender) {
        this.deliveryRepository = deliveryRepository;
        this.mailSender = mailSender;
        this.sender = sender;
    }

    @Transactional
    public void enviarComprobante(PurchaseNotification event) {
        NotificationDelivery delivery = deliveryRepository.findLockedByCompraId(event.compraId())
                .orElseGet(() -> deliveryRepository.saveAndFlush(
                        new NotificationDelivery(event.compraId(), event.eventId())));
        if (delivery.deliveredAt() != null) {
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(event.emailDestino());
        message.setSubject("Comprobante de compra " + event.compraId());
        message.setText(comprobante(event));
        mailSender.send(message);

        delivery.markDelivered(Instant.now());
        deliveryRepository.save(delivery);
    }

    private static String comprobante(PurchaseNotification event) {
        StringBuilder text = new StringBuilder()
                .append("Hola ").append(event.nombreDestinatario()).append(",\n\n")
                .append("Tu compra ").append(event.compraId()).append(" fue confirmada el ")
                .append(event.fechaCompra()).append(".\n\n")
                .append("Detalle:\n");
        for (PurchaseNotification.Item item : event.items()) {
            text.append("- ").append(item.tituloSnapshot())
                    .append(" x ").append(item.cantidad())
                    .append(": ").append(money(item.subtotalMinor(), event.moneda()))
                    .append('\n');
        }
        return text.append("\nSubtotal: ").append(money(event.subtotalMinor(), event.moneda()))
                .append("\nDescuento: ").append(money(event.descuentoAplicadoMinor(), event.moneda()))
                .append("\nTotal: ").append(money(event.totalFinalMinor(), event.moneda()))
                .append("\n\nGracias por tu compra.\n").toString();
    }

    private static String money(long minor, String currency) {
        return currency + " " + BigDecimal.valueOf(minor, 2).toPlainString();
    }
}
