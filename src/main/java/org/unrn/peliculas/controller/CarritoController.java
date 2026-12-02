package org.unrn.peliculas.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.service.ICarritoService;
import org.unrn.peliculas.service.ClienteIdentityService;

@RestController
@RequestMapping("/carrito")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class CarritoController {

    @Autowired
    private ICarritoService carritoService;

    @Autowired
    private ClienteIdentityService clienteIdentityService;

    @PostMapping("/agregar/{idPelicula}")
    public ResponseEntity<Void> agregarAlCarrito(
            @PathVariable Long idPelicula,
            @AuthenticationPrincipal Jwt jwt) {
        carritoService.agregarAlCarrito(clienteIdentityService.obtenerIdCliente(jwt), idPelicula);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    public ResponseEntity<CarritoDTO> obtenerCarrito(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(carritoService.obtenerCarrito(clienteIdentityService.obtenerIdCliente(jwt)));
    }

    @DeleteMapping("/items/{idItemCarrito}")
    public ResponseEntity<Void> eliminarProductoDelCarrito(
            @PathVariable Long idItemCarrito,
            @AuthenticationPrincipal Jwt jwt) {
        carritoService.eliminarProductoDelCarrito(
                idItemCarrito,
                clienteIdentityService.obtenerIdCliente(jwt)
        );
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/comprar")
    public ResponseEntity<CompraDTO> realizarCompra(@AuthenticationPrincipal Jwt jwt) {
        CompraDTO compra = carritoService.realizarCompra(clienteIdentityService.obtenerIdCliente(jwt));
        return ResponseEntity.status(HttpStatus.CREATED).body(compra);
    }

    @GetMapping("/cantidad")
    public ResponseEntity<Integer> cantidadProductos(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(
                carritoService.cantidadProductosDelCarrito(clienteIdentityService.obtenerIdCliente(jwt))
        );
    }

    @GetMapping("/total")
    public ResponseEntity<Double> sumaTotal(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(carritoService.sumaTotalCompra(clienteIdentityService.obtenerIdCliente(jwt)));
    }
}