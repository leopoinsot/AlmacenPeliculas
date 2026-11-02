package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.service.ICarritoService;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CarritoController.class)
class CarritoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ICarritoService carritoService;

    @Test
    void agregarAlCarrito_ShouldReturnCreated() throws Exception {
        Long idCliente = 1L;
        Long idPelicula = 5L;

        doNothing().when(carritoService).agregarAlCarrito(idCliente, idPelicula);

        mockMvc.perform(post("/carrito/{idCliente}/agregar/{idPelicula}", idCliente, idPelicula))
                .andExpect(status().isCreated());

        verify(carritoService, times(1)).agregarAlCarrito(idCliente, idPelicula);
    }

    @Test
    void obtenerCarrito_ShouldReturnCarritoDTO() throws Exception {
        Long idCliente = 1L;
        CarritoDTO carritoMock = new CarritoDTO(10L, idCliente, List.of());

        when(carritoService.obtenerCarrito(idCliente)).thenReturn(carritoMock);

        mockMvc.perform(get("/carrito/{idCliente}", idCliente)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCarrito").value(10L))
                .andExpect(jsonPath("$.idCliente").value(idCliente));

        verify(carritoService, times(1)).obtenerCarrito(idCliente);
    }

    @Test
    void eliminarProductoDelCarrito_ShouldReturnNoContent() throws Exception {
        Long idCliente = 1L;
        Long idItemCarrito = 3L;

        doNothing().when(carritoService).eliminarProductoDelCarrito(idItemCarrito, idCliente);

        mockMvc.perform(delete("/carrito/{idCliente}/items/{idItemCarrito}", idCliente, idItemCarrito))
                .andExpect(status().isNoContent());

        verify(carritoService, times(1)).eliminarProductoDelCarrito(idItemCarrito, idCliente);
    }

    @Test
    void realizarCompra_ShouldReturnCreatedCompraDTO() throws Exception {
        Long idCliente = 1L;
        CompraDTO compraMock = new CompraDTO(100L, LocalDateTime.now(), 15000.0, 0.0, idCliente, List.of());

        when(carritoService.realizarCompra(idCliente)).thenReturn(compraMock);

        mockMvc.perform(post("/carrito/{idCliente}/comprar", idCliente)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCompra").value(100L))
                .andExpect(jsonPath("$.total").value(15000.0));

        verify(carritoService, times(1)).realizarCompra(idCliente);
    }

    @Test
    void cantidadProductos_ShouldReturnInteger() throws Exception {
        Long idCliente = 1L;
        int cantidadEsperada = 3;

        when(carritoService.cantidadProductosDelCarrito(idCliente)).thenReturn(cantidadEsperada);

        mockMvc.perform(get("/carrito/{idCliente}/cantidad", idCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(cantidadEsperada));

        verify(carritoService, times(1)).cantidadProductosDelCarrito(idCliente);
    }

    @Test
    void sumaTotal_ShouldReturnDouble() throws Exception {
        Long idCliente = 1L;
        Double totalEsperado = 35000.0;

        when(carritoService.sumaTotalCompra(idCliente)).thenReturn(totalEsperado);

        mockMvc.perform(get("/carrito/{idCliente}/total", idCliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(totalEsperado));

        verify(carritoService, times(1)).sumaTotalCompra(idCliente);
    }
}