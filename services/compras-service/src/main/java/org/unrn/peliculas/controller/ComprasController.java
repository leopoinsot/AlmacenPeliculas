package org.unrn.peliculas.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.unrn.peliculas.model.CheckoutStatusResponse;
import org.unrn.peliculas.model.CheckoutState;
import org.unrn.peliculas.model.CompraResponse;
import org.unrn.peliculas.repository.PurchaseRepository;
import org.unrn.peliculas.service.CompraCheckoutService;
import org.unrn.peliculas.service.CompraResponseMapper;

import java.util.List;

@RestController
@RequestMapping("/compras")
public class ComprasController {

    private final CompraCheckoutService checkoutService;
    private final PurchaseRepository purchaseRepository;
    private final CompraResponseMapper responseMapper;

    public ComprasController(
            CompraCheckoutService checkoutService,
            PurchaseRepository purchaseRepository,
            CompraResponseMapper responseMapper) {
        this.checkoutService = checkoutService;
        this.purchaseRepository = purchaseRepository;
        this.responseMapper = responseMapper;
    }

    @PostMapping
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<CompraResponse> checkout(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        var result = checkoutService.checkout(jwt, idempotencyKey);
        return ResponseEntity.status(result.confirmed() ? HttpStatus.CREATED : HttpStatus.ACCEPTED)
                .body(result.purchase());
    }

    @GetMapping("/{id}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<?> obtenerCompra(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        String subject = jwt.getSubject();
        return purchaseRepository.findByIdAndSubject(id, subject)
                .map(purchase -> {
                    if (purchase.state() == CheckoutState.CONFIRMED) {
                        return ResponseEntity.ok(responseMapper.from(purchase));
                    }
                    var attempt = checkoutService.ownedAttempt(purchase.checkoutId(), subject);
                    return ResponseEntity.status(HttpStatus.ACCEPTED).body(
                            new CheckoutStatusResponse(attempt.checkoutId(), attempt.state().name(),
                                    attempt.updatedAt(), responseMapper.pending(attempt)));
                })
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe la compra."));
    }

    @GetMapping
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public List<CompraResponse> historial(@AuthenticationPrincipal Jwt jwt) {
        return purchaseRepository.findAllBySubjectAndStateOrderByFechaDesc(
                        jwt.getSubject(), CheckoutState.CONFIRMED)
                .stream().map(responseMapper::from).toList();
    }
}
