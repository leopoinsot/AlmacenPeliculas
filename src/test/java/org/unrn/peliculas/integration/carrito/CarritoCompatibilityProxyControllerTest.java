package org.unrn.peliculas.integration.carrito;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class CarritoCompatibilityProxyControllerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proxyLecturaConservaQueryYJwtYDevuelveRespuestaBackend() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CarritoCompatibilityProxyController(
                builder.baseUrl("http://carrito-service").build());
        authenticate();
        server.expect(requestTo("http://carrito-service/carrito/total?moneda=ARS"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer gateway-token"))
                .andExpect(header("Accept", "application/json"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"total\":25}"));

        var response = controller.proxyLectura(request(
                "GET", "/carrito/total", "moneda=ARS", null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("{\"total\":25}");
        server.verify();
    }

    @Test
    void proxyAgregarRespetaTipoDeContenidoYRespuestasSinContentType() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CarritoCompatibilityProxyController(
                builder.baseUrl("http://carrito-service").build());
        server.expect(requestTo("http://carrito-service/carrito/agregar/7"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", "application/json"))
                .andRespond(withStatus(HttpStatus.CREATED).body("added"));

        var response = controller.proxyAgregar(request(
                "POST", "/carrito/agregar/7", null, MediaType.APPLICATION_JSON_VALUE));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getContentType()).isNull();
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8)).isEqualTo("added");
        server.verify();
    }

    @Test
    void proxyBorradoPropagaLaRutaDeCheckout() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CarritoCompatibilityProxyController(
                builder.baseUrl("http://carrito-service").build());
        server.expect(requestTo("http://carrito-service/carrito/checkout"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        var response = controller.proxyBorrado(request("DELETE", "/carrito/checkout", null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        server.verify();
    }

    private static void authenticate() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("gateway-token")
                .header("alg", "none")
                .subject("subject-1")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private static HttpServletRequest request(String method, String uri, String query, String contentType) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setRequestURI(uri);
        request.setQueryString(query);
        if (contentType != null) {
            request.setContentType(contentType);
        }
        request.addHeader("Accept", "application/json");
        request.addHeader("X-Not-Forwarded", "ignored");
        return request;
    }
}
