package org.unrn.peliculas.integration.compras;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.unrn.peliculas.integration.catalogo.CatalogoBearerTokenInterceptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class CompraCompatibilityProxyControllerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proxyPreservaClaveIdempotenteJwtYRespuestaDeCompras() {
        RestClient.Builder builder = RestClient.builder()
                .requestInterceptor(new CatalogoBearerTokenInterceptor());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CompraCompatibilityProxyController(
                builder.baseUrl("http://compras-service").build());
        String responseBody = "{\"idCompra\":\"checkout-1\",\"estado\":\"CONFIRMED\"}";
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("user-jwt")
                .header("alg", "none")
                .subject("subject-1")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        server.expect(requestTo("http://compras-service/compras"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "request-key"))
                .andExpect(header("Authorization", "Bearer user-jwt"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseBody));

        var response = controller.comprar("request-key");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(responseBody.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        server.verify();
    }

    @Test
    void proxyGeneraClaveIdempotenteCuandoNoSeProveeYAdmiteRespuestaSinContentType() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CompraCompatibilityProxyController(
                builder.baseUrl("http://compras-service").build());
        server.expect(requestTo("http://compras-service/compras"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(request -> assertThat(request.getHeaders().getFirst("Idempotency-Key"))
                        .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        var response = controller.comprar(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getHeaders().getContentType()).isNull();
        server.verify();
    }
}
