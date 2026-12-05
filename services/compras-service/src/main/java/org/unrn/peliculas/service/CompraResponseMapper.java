package org.unrn.peliculas.service;

import org.springframework.stereotype.Component;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CompraResponse;
import org.unrn.peliculas.model.CustomerSnapshot;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.model.PurchaseItemSnapshot;

import java.time.ZoneOffset;
import java.util.List;

@Component
public class CompraResponseMapper {

    public CompraResponse from(PurchaseDocument purchase) {
        return new CompraResponse(
                purchase.id(),
                java.time.LocalDateTime.ofInstant(purchase.fecha(), ZoneOffset.UTC),
                major(purchase.totalFinalMinor()),
                major(purchase.descuentoAplicadoMinor()),
                customer(purchase.customer()),
                purchase.items().stream().map(this::detail).toList(),
                purchase.state().name(),
                purchase.currency(),
                purchase.subtotalMinor(),
                purchase.descuentoAplicadoMinor(),
                purchase.totalFinalMinor());
    }

    public CompraResponse pending(CheckoutAttempt attempt) {
        return new CompraResponse(
                attempt.checkoutId(),
                java.time.LocalDateTime.ofInstant(attempt.createdAt(), ZoneOffset.UTC),
                major(attempt.totalFinalMinor()),
                major(attempt.descuentoAplicadoMinor()),
                customer(attempt.customer()),
                attempt.items().stream().map(this::detail).toList(),
                attempt.state().name(),
                attempt.currency(),
                attempt.subtotalMinor(),
                attempt.descuentoAplicadoMinor(),
                attempt.totalFinalMinor());
    }

    private CompraResponse.DetalleCompraResponse detail(PurchaseItemSnapshot item) {
        var movie = new CompraResponse.PeliculaResponse(
                item.peliculaId(),
                item.titulo(),
                item.fechaSalida(),
                item.actores().stream().map(actor ->
                        new CompraResponse.PersonResponse(null, actor)).toList(),
                item.directores().stream().map(director ->
                        new CompraResponse.PersonResponse(null, director)).toList(),
                item.formato(),
                item.genero(),
                item.sinopsis(),
                item.condicion(),
                item.imagenChica(),
                item.imagenGrande(),
                major(Math.addExact(item.precioUnitarioMinor(), item.descuentoUnitarioMinor())),
                major(item.precioUnitarioMinor()),
                item.stockAtPurchase());
        return new CompraResponse.DetalleCompraResponse(
                item.detailId(),
                movie,
                item.cantidad(),
                major(item.precioUnitarioMinor()));
    }

    private static CompraResponse.ClienteResponse customer(CustomerSnapshot customer) {
        if (customer == null) {
            return new CompraResponse.ClienteResponse(null, null, null, null, null, List.of());
        }
        return new CompraResponse.ClienteResponse(
                null, customer.nombre(), customer.apellido(), customer.email(), null, List.of());
    }

    private static double major(long minor) {
        return java.math.BigDecimal.valueOf(minor, 2).doubleValue();
    }
}
