package org.unrn.peliculas.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.service.ICarritoService;

@RestController
@RequestMapping("/carrito")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class CarritoController {

    @Autowired
    private ICarritoService carritoService;

    @PostMapping("/{idCliente}/agregar/{idPelicula}")
    public ResponseEntity<Void> agregarAlCarrito(
            @PathVariable Long idCliente,
            @PathVariable Long idPelicula) {
        carritoService.agregarAlCarrito(idCliente, idPelicula);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/{idCliente}")
    public ResponseEntity<CarritoDTO> obtenerCarrito(@PathVariable Long idCliente) {
        return ResponseEntity.ok(carritoService.obtenerCarrito(idCliente));
    }

    @DeleteMapping("/{idCliente}/items/{idItemCarrito}")
    public ResponseEntity<Void> eliminarProductoDelCarrito(
            @PathVariable Long idCliente,
            @PathVariable Long idItemCarrito) {
        carritoService.eliminarProductoDelCarrito(idItemCarrito, idCliente);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idCliente}/comprar")
    public ResponseEntity<CompraDTO> realizarCompra(@PathVariable Long idCliente) {
        CompraDTO compra = carritoService.realizarCompra(idCliente);
        return ResponseEntity.status(HttpStatus.CREATED).body(compra);
    }

    @GetMapping("/{idCliente}/cantidad")
    public ResponseEntity<Integer> cantidadProductos(@PathVariable Long idCliente) {
        return ResponseEntity.ok(carritoService.cantidadProductosDelCarrito(idCliente));
    }

    @GetMapping("/{idCliente}/total")
    public ResponseEntity<Double> sumaTotal(@PathVariable Long idCliente) {
        return ResponseEntity.ok(carritoService.sumaTotalCompra(idCliente));
    }
}