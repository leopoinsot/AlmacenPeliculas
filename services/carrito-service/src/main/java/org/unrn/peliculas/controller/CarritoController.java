package org.unrn.peliculas.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteCarritoDTO;
import org.unrn.peliculas.service.ICarritoService;

import java.util.List;

@RestController
@RequestMapping("/carrito")
public class CarritoController {

    private final ICarritoService carritoService;

    public CarritoController(ICarritoService carritoService) {
        this.carritoService = carritoService;
    }

    @PostMapping("/agregar/{idPelicula}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> agregarAlCarrito(
            @PathVariable Long idPelicula,
            @AuthenticationPrincipal Jwt jwt) {
        carritoService.agregarAlCarrito(jwt.getSubject(), idPelicula);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<CarritoDTO> obtenerCarrito(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(carritoService.obtenerCarrito(jwt.getSubject(), clienteDesde(jwt)));
    }

    @GetMapping("/checkout")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<CarritoDTO> obtenerCarritoParaCheckout(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(carritoService.obtenerCarrito(jwt.getSubject(), clienteDesde(jwt)));
    }

    @DeleteMapping("/items/{idItemCarrito}")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> eliminarProductoDelCarrito(
            @PathVariable Long idItemCarrito,
            @AuthenticationPrincipal Jwt jwt) {
        carritoService.eliminarProductoDelCarrito(idItemCarrito, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cantidad")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Integer> cantidadProductos(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(carritoService.cantidadProductosDelCarrito(jwt.getSubject()));
    }

    @GetMapping("/total")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Double> sumaTotal(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(carritoService.sumaTotalCompra(jwt.getSubject()));
    }

    @DeleteMapping("/checkout")
    @Operation(security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> completarCheckout(@AuthenticationPrincipal Jwt jwt) {
        carritoService.vaciarCarrito(jwt.getSubject());
        return ResponseEntity.noContent().build();
    }

    private static ClienteCarritoDTO clienteDesde(Jwt jwt) {
        return new ClienteCarritoDTO(
                null,
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("email"),
                null,
                List.of()
        );
    }
}