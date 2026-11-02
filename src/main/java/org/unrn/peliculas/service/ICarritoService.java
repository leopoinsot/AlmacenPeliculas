package org.unrn.peliculas.service;

import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.CompraDTO;

public interface ICarritoService {
    void agregarAlCarrito(Long clienteId, Long peliculaId);
    CarritoDTO obtenerCarrito(Long clienteId);
    void eliminarProductoDelCarrito(Long itemCarritoId, Long clienteId);
    CompraDTO realizarCompra(Long clienteId);
    int cantidadProductosDelCarrito(Long clienteId);
    Double sumaTotalCompra(Long clienteId);
}