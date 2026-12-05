package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockReservationTest {

    @Test
    void gestionaEstadosTerminalesYExponeUnaCopiaDeSusLineas() {
        StockReservation reservation = new StockReservation("checkout-1",
                List.of(new StockReservationLine(7L, 2)), Instant.now(), Instant.now().plusSeconds(60));

        assertThat(reservation.status()).isEqualTo(StockReservation.ReservationStatus.ACTIVE);
        assertThat(reservation.items()).singleElement().satisfies(line -> {
            assertThat(line.peliculaId()).isEqualTo(7L);
            assertThat(line.cantidad()).isEqualTo(2);
        });
        assertThatThrownBy(() -> reservation.items().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> reservation.liberar(StockReservation.ReservationStatus.CONFIRMED, Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);

        reservation.confirmar(Instant.now());
        assertThat(reservation.status()).isEqualTo(StockReservation.ReservationStatus.CONFIRMED);
        assertThat(reservation.completedAt()).isNotNull();
    }
}
