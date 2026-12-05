package org.unrn.peliculas.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.unrn.peliculas.model.dto.StockReservationRequest;
import org.unrn.peliculas.model.dto.StockReservationResponse;
import org.unrn.peliculas.service.StockReservationService;

@RestController
@RequestMapping("/stock/reservas")
public class StockReservationController {

    private final StockReservationService reservationService;

    public StockReservationController(StockReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<StockReservationResponse> reservar(@RequestBody StockReservationRequest request) {
        var reservation = reservationService.reservar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(StockReservationResponse.from(reservation));
    }

    @PostMapping("/{checkoutId}/confirmar")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<StockReservationResponse> confirmar(@PathVariable String checkoutId) {
        return ResponseEntity.ok(StockReservationResponse.from(reservationService.confirmar(checkoutId)));
    }

    @PostMapping("/{checkoutId}/liberar")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<StockReservationResponse> liberar(@PathVariable String checkoutId) {
        return ResponseEntity.ok(StockReservationResponse.from(reservationService.liberar(checkoutId)));
    }

    @GetMapping("/{checkoutId}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<StockReservationResponse> consultar(@PathVariable String checkoutId) {
        return ResponseEntity.ok(StockReservationResponse.from(reservationService.consultar(checkoutId)));
    }
}
