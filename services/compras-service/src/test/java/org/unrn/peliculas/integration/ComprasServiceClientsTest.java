package org.unrn.peliculas.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.unrn.peliculas.model.ReservationState;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ComprasServiceClientsTest {

    @AfterEach
    void limpiarContextoDeSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void consultaDescuentosPropagandoElBearerTokenYLosIdsSolicitados() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient descuentos = builder.clone()
                .baseUrl("http://descuentos.test")
                .requestInterceptor(new CurrentBearerTokenInterceptor())
                .build();
        ComprasServiceClients clients = new ComprasServiceClients(
                RestClient.builder().baseUrl("http://catalogo.test").build(),
                RestClient.builder().baseUrl("http://carrito.test").build(),
                descuentos);
        Jwt jwt = Jwt.withTokenValue("access-token").header("alg", "none").subject("user-1").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));

        server.expect(requestTo(
                        "http://descuentos.test/descuentos/vigentes?peliculaIds=7&peliculaIds=12"))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(clients.obtenerDescuentosVigentes(List.of(7L, 12L))).isEmpty();
        server.verify();
    }

    @Test
    void ejecutaOperacionesDeCatalogoReservaYCarrito() {
        RestClient.Builder catalogBuilder = RestClient.builder();
        RestClient.Builder cartBuilder = RestClient.builder();
        RestClient.Builder discountBuilder = RestClient.builder();
        MockRestServiceServer catalogServer = MockRestServiceServer.bindTo(catalogBuilder).build();
        MockRestServiceServer cartServer = MockRestServiceServer.bindTo(cartBuilder).build();
        ComprasServiceClients clients = new ComprasServiceClients(
                catalogBuilder.clone().baseUrl("http://catalogo.test").build(),
                cartBuilder.clone().baseUrl("http://carrito.test").build(),
                discountBuilder.clone().baseUrl("http://descuentos.test").build());

        catalogServer.expect(requestTo("http://catalogo.test/peliculas/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"idPelicula":7,"titulo":"Film","actores":[],"directores":[],"precio":25.0,
                         "precioUnitarioConDescuento":25.0,"stock":3}
                        """, MediaType.APPLICATION_JSON));
        catalogServer.expect(requestTo("http://catalogo.test/stock/reservas"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(reservationJson("ACTIVE"), MediaType.APPLICATION_JSON));
        catalogServer.expect(requestTo("http://catalogo.test/stock/reservas/checkout-1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(reservationJson("ACTIVE"), MediaType.APPLICATION_JSON));
        catalogServer.expect(requestTo("http://catalogo.test/stock/reservas/checkout-1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        catalogServer.expect(requestTo("http://catalogo.test/stock/reservas/checkout-1/confirmar"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(reservationJson("CONFIRMED"), MediaType.APPLICATION_JSON));
        catalogServer.expect(requestTo("http://catalogo.test/stock/reservas/checkout-1/liberar"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(reservationJson("RELEASED"), MediaType.APPLICATION_JSON));
        cartServer.expect(requestTo("http://carrito.test/carrito/checkout"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"idCarrito\":1,\"items\":[]}", MediaType.APPLICATION_JSON));
        cartServer.expect(requestTo("http://carrito.test/carrito/checkout"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess());

        assertThat(clients.obtenerPelicula(7L).idPelicula()).isEqualTo(7L);
        assertThat(clients.reservar(new ReservationRequest("checkout-1", List.of(
                new ReservationRequest.Item(7L, 1)))).estado()).isEqualTo(ReservationState.ACTIVE);
        assertThat(clients.consultarReserva("checkout-1")).get()
                .extracting("estado").isEqualTo(ReservationState.ACTIVE);
        assertThat(clients.consultarReserva("checkout-1")).isEmpty();
        assertThat(clients.confirmarReserva("checkout-1").estado()).isEqualTo(ReservationState.CONFIRMED);
        assertThat(clients.liberarReserva("checkout-1").estado()).isEqualTo(ReservationState.RELEASED);
        assertThat(clients.obtenerCarritoCheckout().items()).isEmpty();
        clients.vaciarCarrito();

        catalogServer.verify();
        cartServer.verify();
    }

    private static String reservationJson(String state) {
        return "{\"checkoutId\":\"checkout-1\",\"estado\":\"" + state
                + "\",\"expiresAt\":\"2030-01-01T00:00:00Z\",\"items\":[]}";
    }
}
