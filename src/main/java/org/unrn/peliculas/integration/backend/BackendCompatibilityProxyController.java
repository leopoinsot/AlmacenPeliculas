package org.unrn.peliculas.integration.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Set;

@RestController
public class BackendCompatibilityProxyController {

    private static final Set<String> FORWARDED_REQUEST_HEADERS = Set.of(
            HttpHeaders.ACCEPT.toLowerCase(),
            HttpHeaders.CONTENT_TYPE.toLowerCase(),
            "idempotency-key"
    );

    private final RestClient comprasRestClient;
    private final RestClient usuariosRestClient;
    private final RestClient descuentosRestClient;
    private final RestClient ratingsRestClient;

    public BackendCompatibilityProxyController(
            @Qualifier("comprasRestClient") RestClient comprasRestClient,
            @Qualifier("usuariosRestClient") RestClient usuariosRestClient,
            @Qualifier("descuentosRestClient") RestClient descuentosRestClient,
            @Qualifier("ratingsRestClient") RestClient ratingsRestClient) {
        this.comprasRestClient = comprasRestClient;
        this.usuariosRestClient = usuariosRestClient;
        this.descuentosRestClient = descuentosRestClient;
        this.ratingsRestClient = ratingsRestClient;
    }

    @RequestMapping(path = {"/compras", "/compras/**"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<byte[]> compras(HttpServletRequest request) throws IOException {
        return proxy(comprasRestClient, request);
    }

    @RequestMapping(path = {"/usuarios", "/usuarios/**"}, method = RequestMethod.GET)
    public ResponseEntity<byte[]> usuarios(HttpServletRequest request) throws IOException {
        return proxy(usuariosRestClient, request);
    }

    @RequestMapping(path = {"/descuentos", "/descuentos/**"},
            method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT,
                    RequestMethod.PATCH, RequestMethod.DELETE})
    public ResponseEntity<byte[]> descuentos(HttpServletRequest request) throws IOException {
        return proxy(descuentosRestClient, request);
    }

    @RequestMapping(path = {"/ratings", "/ratings/**"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<byte[]> ratings(HttpServletRequest request) throws IOException {
        return proxy(ratingsRestClient, request);
    }

    private static ResponseEntity<byte[]> proxy(RestClient client, HttpServletRequest incoming) throws IOException {
        String pathAndQuery = incoming.getRequestURI();
        if (incoming.getQueryString() != null) {
            pathAndQuery += "?" + incoming.getQueryString();
        }

        RestClient.RequestBodySpec request = client.method(HttpMethod.valueOf(incoming.getMethod()))
                .uri(pathAndQuery)
                .headers(headers -> {
                    var names = incoming.getHeaderNames();
                    while (names.hasMoreElements()) {
                        String name = names.nextElement();
                        if (FORWARDED_REQUEST_HEADERS.contains(name.toLowerCase())) {
                            headers.set(name, incoming.getHeader(name));
                        }
                    }
                    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                    if (authentication instanceof JwtAuthenticationToken jwt) {
                        headers.setBearerAuth(jwt.getToken().getTokenValue());
                    }
                });

        if (HttpMethod.POST.matches(incoming.getMethod()) || HttpMethod.PUT.matches(incoming.getMethod())
                || HttpMethod.PATCH.matches(incoming.getMethod())) {
            request.body(incoming.getInputStream().readAllBytes());
        }

        return request.exchange((clientRequest, clientResponse) -> {
            HttpHeaders responseHeaders = new HttpHeaders();
            if (clientResponse.getHeaders().getContentType() != null) {
                responseHeaders.setContentType(clientResponse.getHeaders().getContentType());
            }
            if (clientResponse.getHeaders().getLocation() != null) {
                responseHeaders.setLocation(clientResponse.getHeaders().getLocation());
            }
            return new ResponseEntity<>(
                    clientResponse.getBody().readAllBytes(),
                    responseHeaders,
                    clientResponse.getStatusCode());
        });
    }
}
