package org.unrn.peliculas.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.unrn.peliculas.model.dto.StockReservationRequest;
import org.unrn.peliculas.model.entity.StockReservation;
import org.unrn.peliculas.model.entity.StockReservationLine;
import org.unrn.peliculas.service.StockReservationService;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StockReservationControllerTest {

    private StockReservationService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(StockReservationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StockReservationController(service)).build();
    }

    @Test
    void creaReservaYDevuelveSuEstadoYLineas() throws Exception {
        when(service.reservar(any())).thenReturn(reservation("checkout-1", StockReservation.ReservationStatus.ACTIVE));

        mockMvc.perform(post("/stock/reservas")
                        .contentType("application/json")
                        .content("{\"checkoutId\":\"checkout-1\",\"items\":[{\"peliculaId\":7,\"cantidad\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.checkoutId").value("checkout-1"))
                .andExpect(jsonPath("$.estado").value("ACTIVE"))
                .andExpect(jsonPath("$.items[0].peliculaId").value(7))
                .andExpect(jsonPath("$.items[0].cantidad").value(2));

        var captor = org.mockito.ArgumentCaptor.forClass(StockReservationRequest.class);
        verify(service).reservar(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().checkoutId()).isEqualTo("checkout-1");
    }

    @Test
    void delegaLasOperacionesDeConfirmarLiberarYConsultar() throws Exception {
        when(service.confirmar("checkout-2"))
                .thenReturn(reservation("checkout-2", StockReservation.ReservationStatus.CONFIRMED));
        when(service.liberar("checkout-2"))
                .thenReturn(reservation("checkout-2", StockReservation.ReservationStatus.RELEASED));
        when(service.consultar("checkout-2"))
                .thenReturn(reservation("checkout-2", StockReservation.ReservationStatus.ACTIVE));

        mockMvc.perform(post("/stock/reservas/checkout-2/confirmar"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CONFIRMED"));
        mockMvc.perform(post("/stock/reservas/checkout-2/liberar"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("RELEASED"));
        mockMvc.perform(get("/stock/reservas/checkout-2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isArray());

        verify(service).confirmar("checkout-2");
        verify(service).liberar("checkout-2");
        verify(service).consultar("checkout-2");
    }

    private static StockReservation reservation(String id, StockReservation.ReservationStatus status) {
        StockReservation reservation = new StockReservation(id, List.of(new StockReservationLine(7L, 2)),
                Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-01T00:15:00Z"));
        if (status == StockReservation.ReservationStatus.CONFIRMED) {
            reservation.confirmar(Instant.parse("2026-12-01T00:01:00Z"));
        } else if (status == StockReservation.ReservationStatus.RELEASED) {
            reservation.liberar(status, Instant.parse("2026-12-01T00:01:00Z"));
        }
        return reservation;
    }
}
