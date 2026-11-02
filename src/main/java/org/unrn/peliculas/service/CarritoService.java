package org.unrn.peliculas.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.model.entity.*;
import org.unrn.peliculas.repository.*;

import java.util.NoSuchElementException;

@Service
public class CarritoService implements ICarritoService {

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CompraRepository compraRepository;

    @Autowired
    private PeliculaRepository peliculaRepository;

    @Override
    @Transactional
    public void agregarAlCarrito(Long clienteId, Long peliculaId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("No existe cliente con id " + clienteId));

        Pelicula pelicula = peliculaRepository.findById(peliculaId)
                .orElseThrow(() -> new NoSuchElementException("No existe película con id " + peliculaId));

        cliente.agregarAlCarrito(pelicula);
        clienteRepository.save(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public CarritoDTO obtenerCarrito(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("No existe cliente con id " + clienteId));
        return cliente.carrito();
    }

    @Override
    @Transactional
    public void eliminarProductoDelCarrito(Long itemCarritoId, Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("No existe cliente con id " + clienteId));

        cliente.quitarProductoDelCarrito(itemCarritoId);
        clienteRepository.save(cliente);
    }

    @Override
    @Transactional
    public CompraDTO realizarCompra(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("No existe cliente con id " + clienteId));

        var compraGuardada = cliente.confirmarCompra();
        clienteRepository.save(cliente);
        compraRepository.save(compraGuardada);

        return compraGuardada.toDTO();
    }

    @Override
    @Transactional(readOnly = true)
    public int cantidadProductosDelCarrito(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("No existe cliente con id " + clienteId));
        return cliente.cantidadProductosEnCarrito();
    }

    @Override
    @Transactional(readOnly = true)
    public Double sumaTotalCompra(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("No existe cliente con id " + clienteId));
        return cliente.sumaTotalCarrito();
    }
}