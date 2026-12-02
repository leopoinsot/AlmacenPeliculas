package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteDTO;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.service.ICarritoService;
import org.unrn.peliculas.service.ClienteIdentityService;
import org.unrn.peliculas.security.KeycloakGrantedAuthoritiesConverter;
import org.unrn.peliculas.security.SecurityConfiguration;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CarritoController.class)
@Import({SecurityConfiguration.class, KeycloakGrantedAuthoritiesConverter.class})
class CarritoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ICarritoService carritoService;

    @MockitoBean
    private ClienteIdentityService clienteIdentityService;

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor clienteAutenticado() {
        return jwt()
                .jwt(token -> token
                        .subject("cliente-keycloak-subject")
                        .claim("email", "cliente@example.com")
                        .claim("given_name", "Cliente")
                        .claim("family_name", "De Prueba"))
                .authorities(new SimpleGrantedAuthority("carrito:cliente"));
    }

    @org.junit.jupiter.api.BeforeEach
    void configurarIdentidadCliente() {
        when(clienteIdentityService.obtenerIdCliente(any(Jwt.class))).thenReturn(1L);
    }

    private ClienteDTO clienteDeEjemplo(Long id) {
        return new ClienteDTO(id, "Cliente", "De Prueba", "cliente@example.com", null, List.of());
    }

    @Test
    void agregarAlCarrito_ShouldReturnCreated() throws Exception {
        Long idCliente = 1L;
        Long idPelicula = 5L;

        doNothing().when(carritoService).agregarAlCarrito(idCliente, idPelicula);

        mockMvc.perform(post("/carrito/agregar/{idPelicula}", idPelicula)
                        .with(clienteAutenticado()))
                .andExpect(status().isCreated());

        verify(carritoService, times(1)).agregarAlCarrito(1L, idPelicula);
    }

    @Test
    void obtenerCarrito_ShouldReturnCarritoDTO() throws Exception {
        Long idCliente = 1L;
        CarritoDTO carritoMock = new CarritoDTO(10L, clienteDeEjemplo(idCliente), List.of());

        when(carritoService.obtenerCarrito(idCliente)).thenReturn(carritoMock);

        mockMvc.perform(get("/carrito")
                        .with(clienteAutenticado())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCarrito").value(10L))
                .andExpect(jsonPath("$.cliente.idCliente").value(idCliente));

        verify(carritoService, times(1)).obtenerCarrito(idCliente);
    }

    @Test
    void eliminarProductoDelCarrito_ShouldReturnNoContent() throws Exception {
        Long idCliente = 1L;
        Long idItemCarrito = 3L;

        doNothing().when(carritoService).eliminarProductoDelCarrito(idItemCarrito, idCliente);

        mockMvc.perform(delete("/carrito/items/{idItemCarrito}", idItemCarrito)
                        .with(clienteAutenticado()))
                .andExpect(status().isNoContent());

        verify(carritoService, times(1)).eliminarProductoDelCarrito(idItemCarrito, 1L);
    }

    @Test
    void realizarCompra_ShouldReturnCreatedCompraDTO() throws Exception {
        Long idCliente = 1L;
        CompraDTO compraMock = new CompraDTO(
                100L, LocalDateTime.now(), 15000.0, 0.0, clienteDeEjemplo(idCliente), List.of()
        );

        when(carritoService.realizarCompra(idCliente)).thenReturn(compraMock);

        mockMvc.perform(post("/carrito/comprar")
                        .with(clienteAutenticado())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCompra").value(100L))
                .andExpect(jsonPath("$.total").value(15000.0));

        verify(carritoService, times(1)).realizarCompra(1L);
    }

    @Test
    void cantidadProductos_ShouldReturnInteger() throws Exception {
        Long idCliente = 1L;
        int cantidadEsperada = 3;

        when(carritoService.cantidadProductosDelCarrito(idCliente)).thenReturn(cantidadEsperada);

        mockMvc.perform(get("/carrito/cantidad")
                        .with(clienteAutenticado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(cantidadEsperada));

        verify(carritoService, times(1)).cantidadProductosDelCarrito(1L);
    }

    @Test
    void sumaTotal_ShouldReturnDouble() throws Exception {
        Long idCliente = 1L;
        Double totalEsperado = 35000.0;

        when(carritoService.sumaTotalCompra(idCliente)).thenReturn(totalEsperado);

        mockMvc.perform(get("/carrito/total")
                        .with(clienteAutenticado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(totalEsperado));

        verify(carritoService, times(1)).sumaTotalCompra(1L);
    }

    @Test
    void obtenerCarrito_sinAutenticacion_devuelve401() throws Exception {
        mockMvc.perform(get("/carrito"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(carritoService, clienteIdentityService);
    }
}