package org.unrn.peliculas.service;

import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteCarritoDTO;

public interface ICarritoService {
    void agregarAlCarrito(String ownerSubject, Long peliculaId);
    CarritoDTO obtenerCarrito(String ownerSubject, ClienteCarritoDTO cliente);
    void eliminarProductoDelCarrito(Long itemCarritoId, String ownerSubject);
    void vaciarCarrito(String ownerSubject);
    int cantidadProductosDelCarrito(String ownerSubject);
    Double sumaTotalCompra(String ownerSubject);
}