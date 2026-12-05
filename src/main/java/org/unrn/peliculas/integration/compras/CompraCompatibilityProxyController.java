package org.unrn.peliculas.integration.compras;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@RestController
public class CompraCompatibilityProxyController {

    private final RestClient comprasRestClient;

    public CompraCompatibilityProxyController(@Qualifier("comprasRestClient") RestClient comprasRestClient) {
        this.comprasRestClient = comprasRestClient;
    }

    @PostMapping("/carrito/comprar")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<byte[]> comprar(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
        String key = idempotencyKey == null || idempotencyKey.isBlank()
                ? UUID.randomUUID().toString()
                : idempotencyKey;
        return comprasRestClient.post()
                .uri("/compras")
                .header("Idempotency-Key", key)
                .exchange((request, response) -> {
                    HttpHeaders headers = new HttpHeaders();
                    if (response.getHeaders().getContentType() != null) {
                        headers.setContentType(response.getHeaders().getContentType());
                    }
                    return new ResponseEntity<>(
                            response.getBody().readAllBytes(),
                            headers,
                            response.getStatusCode());
                });
    }
}
