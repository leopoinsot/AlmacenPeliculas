package org.unrn.peliculas.integration.carrito;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Set;

@RestController
public class CarritoCompatibilityProxyController {

    private static final Set<String> FORWARDED_REQUEST_HEADERS = Set.of(
            HttpHeaders.ACCEPT.toLowerCase(),
            HttpHeaders.CONTENT_TYPE.toLowerCase()
    );

    private final RestClient carritoRestClient;

    public CarritoCompatibilityProxyController(@Qualifier("carritoRestClient") RestClient carritoRestClient) {
        this.carritoRestClient = carritoRestClient;
    }

    @GetMapping({"/carrito", "/carrito/cantidad", "/carrito/total", "/carrito/checkout"})
    public ResponseEntity<byte[]> proxyLectura(HttpServletRequest request) throws IOException {
        return proxy(request);
    }

    @PostMapping("/carrito/agregar/{idPelicula}")
    public ResponseEntity<byte[]> proxyAgregar(HttpServletRequest request) throws IOException {
        return proxy(request);
    }

    @DeleteMapping({"/carrito/items/{idItemCarrito}", "/carrito/checkout"})
    public ResponseEntity<byte[]> proxyBorrado(HttpServletRequest request) throws IOException {
        return proxy(request);
    }

    private ResponseEntity<byte[]> proxy(HttpServletRequest incoming) throws IOException {
        String pathAndQuery = incoming.getRequestURI();
        if (incoming.getQueryString() != null) {
            pathAndQuery += "?" + incoming.getQueryString();
        }

        return carritoRestClient.method(HttpMethod.valueOf(incoming.getMethod()))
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
                })
                .exchange((clientRequest, clientResponse) -> {
                    HttpHeaders responseHeaders = new HttpHeaders();
                    if (clientResponse.getHeaders().getContentType() != null) {
                        responseHeaders.setContentType(clientResponse.getHeaders().getContentType());
                    }
                    return new ResponseEntity<>(
                            clientResponse.getBody().readAllBytes(),
                            responseHeaders,
                            clientResponse.getStatusCode());
                });
    }
}
