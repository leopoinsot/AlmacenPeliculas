package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteCarritoDTO;
import org.unrn.peliculas.security.KeycloakGrantedAuthoritiesConverter;
import org.unrn.peliculas.security.SecurityConfiguration;
import org.unrn.peliculas.service.ICarritoService;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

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

    @Test
    void obtenerCarritoPropagaSubjectYConservaContratoJson() throws Exception {
        var cliente = new ClienteCarritoDTO(null, "Ana", "Prueba", "ana@example.com", null, List.of());
        when(carritoService.obtenerCarrito("sub-ana", cliente))
                .thenReturn(new CarritoDTO(4L, cliente, List.of()));

        mockMvc.perform(get("/carrito")
                        .with(clienteConPermiso("cart-permission-read"))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCarrito").value(4))
                .andExpect(jsonPath("$.cliente.nombre").value("Ana"))
                .andExpect(jsonPath("$.items").isArray());

        verify(carritoService).obtenerCarrito(eq("sub-ana"), argThat(actual ->
                actual.nombre().equals("Ana") && actual.email().equals("ana@example.com")));
    }

    @Test
    void agregarUsaElSubjectDelJwt() throws Exception {
        mockMvc.perform(post("/carrito/agregar/7")
                        .with(clienteConPermiso("cart-permission-add")))
                .andExpect(status().isCreated());

        verify(carritoService).agregarAlCarrito("sub-ana", 7L);
    }

    @Test
    void agregarSinPermisoEsRechazado() throws Exception {
        mockMvc.perform(post("/carrito/agregar/7")
                        .with(jwt().jwt(token -> token.subject("sub-ana"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(carritoService);
    }

    @Test
    void completarCheckoutRequierePermisoDeCompra() throws Exception {
        when(carritoService.obtenerCarrito(eq("sub-ana"), any()))
                .thenReturn(new CarritoDTO(4L, null, List.of()));

        mockMvc.perform(get("/carrito/checkout")
                        .with(clienteConPermiso("cart-permission-purchase")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        mockMvc.perform(delete("/carrito/checkout")
                        .with(clienteConPermiso("cart-permission-purchase")))
                .andExpect(status().isNoContent());

        verify(carritoService).obtenerCarrito(eq("sub-ana"), any());
        verify(carritoService).vaciarCarrito("sub-ana");
    }

    @Test
    void consultarCantidadTotalYEliminarItemPropagaElSubjectAutenticado() throws Exception {
        when(carritoService.cantidadProductosDelCarrito("sub-ana")).thenReturn(2);
        when(carritoService.sumaTotalCompra("sub-ana")).thenReturn(250.0);

        mockMvc.perform(get("/carrito/cantidad")
                        .with(clienteConPermiso("cart-permission-read")))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));
        mockMvc.perform(get("/carrito/total")
                        .with(clienteConPermiso("cart-permission-read")))
                .andExpect(status().isOk())
                .andExpect(content().string("250.0"));
        mockMvc.perform(delete("/carrito/items/12")
                        .with(clienteConPermiso("cart-permission-delete")))
                .andExpect(status().isNoContent());

        verify(carritoService).cantidadProductosDelCarrito("sub-ana");
        verify(carritoService).sumaTotalCompra("sub-ana");
        verify(carritoService).eliminarProductoDelCarrito(12L, "sub-ana");
    }

    private static SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor clienteConPermiso(String permiso) {
        return jwt()
                .jwt(token -> token
                        .subject("sub-ana")
                        .claim("email", "ana@example.com")
                        .claim("given_name", "Ana")
                        .claim("family_name", "Prueba"))
                .authorities(new SimpleGrantedAuthority(permiso));
    }
}
