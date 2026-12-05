package org.unrn.peliculas.integration.catalogo;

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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class CatalogoCompatibilityProxyControllerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proxyGetConservaQueryYJwtYNoRequiereBody() throws Exception {
        RestClient.Builder builder = RestClient.builder()
                .requestInterceptor(new CatalogoBearerTokenInterceptor());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CatalogoCompatibilityProxyController(
                builder.baseUrl("http://catalogo-service").build());
        authenticate();
        server.expect(requestTo("http://catalogo-service/peliculas?genero=drama"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", org.hamcrest.Matchers.startsWith("Bearer ")))
                .andExpect(header("Accept", "application/json"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("[]"));

        var response = controller.proxy(request("GET", "/peliculas", "genero=drama", null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8)).isEqualTo("[]");
        server.verify();
    }

    @Test
    void proxyPostYPutReenvianElBody() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CatalogoCompatibilityProxyController(
                builder.baseUrl("http://catalogo-service").build());
        server.expect(requestTo("http://catalogo-service/peliculas"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"titulo\":\"Nueva\"}"))
                .andRespond(withStatus(HttpStatus.CREATED));
        server.expect(requestTo("http://catalogo-service/peliculas/7"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("{\"titulo\":\"Editada\"}"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        var created = controller.proxy(request(
                "POST", "/peliculas", null, "{\"titulo\":\"Nueva\"}"));
        var updated = controller.proxy(request(
                "PUT", "/peliculas/7", null, "{\"titulo\":\"Editada\"}"));

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        server.verify();
    }

    @Test
    void proxyDeleteNoReenviaBodyYRecordsDtoDeCatalogoTieneAccesores() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var controller = new CatalogoCompatibilityProxyController(
                builder.baseUrl("http://catalogo-service").build());
        server.expect(requestTo("http://catalogo-service/peliculas/7"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        var response = controller.proxy(request("DELETE", "/peliculas/7", null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        server.verify();
        assertThat(new ActorCatalogoDTO(2L, "Actor")).extracting(
                ActorCatalogoDTO::idActor, ActorCatalogoDTO::actor).containsExactly(2L, "Actor");
        assertThat(new DirectorCatalogoDTO(3L, "Director")).extracting(
                DirectorCatalogoDTO::idDirector, DirectorCatalogoDTO::director).containsExactly(3L, "Director");
    }

    private static void authenticate() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("gateway-token")
                .header("alg", "none")
                .subject("subject-1")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private static HttpServletRequest request(String method, String uri, String query, String body) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setRequestURI(uri);
        request.setQueryString(query);
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.addHeader("Accept", "application/json");
        request.addHeader("X-Not-Forwarded", "ignored");
        if (body != null) {
            request.setContent(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        return request;
    }
}
