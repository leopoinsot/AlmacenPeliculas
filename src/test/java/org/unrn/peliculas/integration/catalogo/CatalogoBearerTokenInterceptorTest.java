package org.unrn.peliculas.integration.catalogo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogoBearerTokenInterceptorTest {

    private final CatalogoBearerTokenInterceptor interceptor = new CatalogoBearerTokenInterceptor();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void intercept_propagaElJwtDelUsuarioCuandoExiste() throws Exception {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new JwtAuthenticationToken(
                Jwt.withTokenValue("jwt-value").header("alg", "none").claim("sub", "user").build()));
        SecurityContextHolder.setContext(context);
        var request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://catalogo/peliculas/1"));

        interceptor.intercept(request, new byte[0],
                (outgoing, body) -> new MockClientHttpResponse(new byte[0], HttpStatus.OK));

        assertThat(request.getHeaders().getFirst("Authorization")).isEqualTo("Bearer jwt-value");
    }

    @Test
    void intercept_noAgregaCredencialesCuandoNoHayJwtAutenticado() throws Exception {
        var request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://catalogo/peliculas/1"));

        interceptor.intercept(request, new byte[0],
                (outgoing, body) -> new MockClientHttpResponse(new byte[0], HttpStatus.OK));

        assertThat(request.getHeaders().get("Authorization")).isNull();
    }
}
