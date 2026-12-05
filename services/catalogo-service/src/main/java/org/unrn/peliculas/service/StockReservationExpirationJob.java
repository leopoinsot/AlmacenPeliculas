package org.unrn.peliculas.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class StockReservationExpirationJob {

    private final StockReservationService reservationService;

    public StockReservationExpirationJob(StockReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Scheduled(fixedDelayString = "${app.stock.reservations.expiration-poll-ms:5000}")
    public void expirarReservasVencidas() {
        reservationService.expirarVencidas();
    }
}
