package org.unrn.peliculas.integration.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class BackendCompatibilityProxyControllerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proxyDeComprasConservaJwtClaveIdempotenteYBody() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://compras-service").build();
        var controller = new BackendCompatibilityProxyController(client, client, client, client);
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("gateway-test-token")
                .header("alg", "none")
                .subject("subject-1")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        server.expect(requestTo("http://compras-service/compras?source=gateway"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", org.hamcrest.Matchers.startsWith("Bearer ")))
                .andExpect(header("Idempotency-Key", "request-key"))
                .andExpect(content().json("{\"checkout\":true}"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"estado\":\"CONFIRMED\"}"));

        ResponseEntity<byte[]> response = controller.compras(comprasRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("{\"estado\":\"CONFIRMED\"}");
        server.verify();
    }

    @Test
    void proxyDeRatingsConservaEl409DelServicioBackend() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://ratings-service").build();
        var controller = new BackendCompatibilityProxyController(client, client, client, client);

        server.expect(requestTo("http://ratings-service/ratings/peliculas/42"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"El usuario ya calificó esta película.\"}"));

        ResponseEntity<byte[]> response = controller.ratings(ratingRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("ya calificó");
        server.verify();
    }

    @Test
    void proxyDeDescuentosPublicadosRespondeSinToken() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://descuentos-service").build();
        var controller = new BackendCompatibilityProxyController(client, client, client, client);

        server.expect(requestTo("http://descuentos-service/descuentos/publicados"))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andExpect(request -> assertThat(request.getHeaders().getFirst("Authorization")).isNull())
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("[{\"peliculaId\":7,\"porcentaje\":25.00,\"publicado\":true}]"));

        ResponseEntity<byte[]> response = controller.descuentos(publicadosRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("\"porcentaje\":25.00");
        server.verify();
    }

    @Test
    void proxyDePublicacionDeDescuentosPropagaLaOperacionYElJwt() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://descuentos-service").build();
        var controller = new BackendCompatibilityProxyController(client, client, client, client);
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("gateway-test-token")
                .header("alg", "none")
                .subject("subject-1")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        server.expect(requestTo("http://descuentos-service/descuentos/3/publicar"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", org.hamcrest.Matchers.startsWith("Bearer ")))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"idDescuento\":3,\"peliculaId\":7,\"porcentaje\":25,\"publicado\":true}"));

        ResponseEntity<byte[]> response = controller.descuentos(publicarDescuentoRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("\"publicado\":true");
        server.verify();
    }

    @Test
    void proxyDeUsuariosPropagaRespuestaSinContentType() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://usuarios-service").build();
        var controller = new BackendCompatibilityProxyController(client, client, client, client);

        server.expect(requestTo("http://usuarios-service/usuarios/perfil"))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        ResponseEntity<byte[]> response = controller.usuarios(usuarioRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getHeaders().getContentType()).isNull();
        server.verify();
    }

    private static HttpServletRequest comprasRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/compras");
        request.setQueryString("source=gateway");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.addHeader("Idempotency-Key", "request-key");
        request.setContent("{\"checkout\":true}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return request;
    }

    private static HttpServletRequest ratingRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/ratings/peliculas/42");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent("{\"estrellas\":5}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return request;
    }

    private static HttpServletRequest publicadosRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI("/descuentos/publicados");
        request.addHeader("Authorization", "Bearer expired-token");
        return request;
    }

    private static HttpServletRequest publicarDescuentoRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/descuentos/3/publicar");
        return request;
    }

    private static HttpServletRequest usuarioRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI("/usuarios/perfil");
        return request;
    }
}
