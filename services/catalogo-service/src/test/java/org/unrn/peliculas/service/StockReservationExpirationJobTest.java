package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class StockReservationExpirationJobTest {

    @Test
    void delegaLaExpiracionProgramadaAlServicio() {
        StockReservationService service = mock(StockReservationService.class);

        new StockReservationExpirationJob(service).expirarReservasVencidas();

        verify(service).expirarVencidas();
    }
}
