package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.CheckoutAttempt;
import org.unrn.peliculas.model.CustomerSnapshot;
import org.unrn.peliculas.model.PurchaseDocument;
import org.unrn.peliculas.model.PurchaseItemSnapshot;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CompraResponseMapperTest {

    private final CompraResponseMapper mapper = new CompraResponseMapper();

    @Test
    void mapsPurchaseAndNestedMovieDetailsFromMinorUnits() {
        CheckoutAttempt attempt = attempt("purchase-1", new CustomerSnapshot("Ana", "Doe", "ana@example.test"));
        PurchaseDocument purchase = new PurchaseDocument(attempt, "purchase-1");
        purchase.confirmar();

        var response = mapper.from(purchase);

        assertThat(response.idCompra()).isEqualTo("purchase-1");
        assertThat(response.estado()).isEqualTo("CONFIRMED");
        assertThat(response.total()).isEqualTo(17.0);
        assertThat(response.descuentoAplicado()).isEqualTo(3.0);
        assertThat(response.cliente().nombre()).isEqualTo("Ana");
        assertThat(response.detalles()).singleElement().satisfies(detail -> {
            assertThat(detail.cantidad()).isEqualTo(2);
            assertThat(detail.pelicula().precio()).isEqualTo(11.0);
            assertThat(detail.pelicula().precioUnitarioConDescuento()).isEqualTo(10.0);
            assertThat(detail.pelicula().actores()).extracting("nombre").containsExactly("Actor");
            assertThat(detail.pelicula().directores()).extracting("nombre").containsExactly("Director");
        });
    }

    @Test
    void mapsPendingAttemptWithoutCustomer() {
        CheckoutAttempt attempt = attempt("checkout-2", null);

        var response = mapper.pending(attempt);

        assertThat(response.idCompra()).isEqualTo("checkout-2");
        assertThat(response.estado()).isEqualTo("PREPARED");
        assertThat(response.cliente().nombre()).isNull();
    }

    private static CheckoutAttempt attempt(String id, CustomerSnapshot customer) {
        CheckoutAttempt attempt = new CheckoutAttempt(id, "subject", "key", Instant.parse("2025-01-02T03:04:05Z"));
        attempt.prepare(customer, List.of(new PurchaseItemSnapshot(
                        "detail", 7L, "Film", LocalDate.of(2020, 1, 1),
                        List.of("Actor"), List.of("Director"), "DVD", "Accion", "Sinopsis",
                        "Nuevo", "small", "large", 5, 2, 1000, 100, 2200)),
                2000, 300, 1700, "ARS", Instant.parse("2025-01-02T03:04:05Z"));
        return attempt;
    }
}
