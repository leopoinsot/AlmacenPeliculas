package org.unrn.peliculas.integration.catalogo;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Set;

@RestController
public class CatalogoCompatibilityProxyController {

    private static final Set<String> FORWARDED_REQUEST_HEADERS = Set.of(
            HttpHeaders.ACCEPT.toLowerCase(),
            HttpHeaders.CONTENT_TYPE.toLowerCase()
    );
    private final RestClient restClient;

    public CatalogoCompatibilityProxyController(@Qualifier("catalogoRestClient") RestClient catalogoRestClient) {
        this.restClient = catalogoRestClient;
    }

    @RequestMapping(path = {"/peliculas", "/peliculas/**"},
            method = {org.springframework.web.bind.annotation.RequestMethod.GET,
                    org.springframework.web.bind.annotation.RequestMethod.POST,
                    org.springframework.web.bind.annotation.RequestMethod.PUT,
                    org.springframework.web.bind.annotation.RequestMethod.DELETE})
    public ResponseEntity<byte[]> proxy(HttpServletRequest incoming) throws IOException {
        String pathAndQuery = incoming.getRequestURI();
        if (incoming.getQueryString() != null) {
            pathAndQuery += "?" + incoming.getQueryString();
        }

        var request = restClient.method(HttpMethod.valueOf(incoming.getMethod()))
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
        if (hasBody(incoming.getMethod())) {
            request.body(incoming.getInputStream().readAllBytes());
        }

        return request.exchange((clientRequest, clientResponse) -> {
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

    private static boolean hasBody(String method) {
        return HttpMethod.POST.matches(method) || HttpMethod.PUT.matches(method);
    }
}
