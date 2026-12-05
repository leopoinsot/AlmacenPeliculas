package org.unrn.peliculas.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteCarritoDTO;
import org.unrn.peliculas.model.entity.Carrito;
import org.unrn.peliculas.repository.CarritoRepository;
import org.unrn.peliculas.repository.CatalogoProjectionRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class CarritoService implements ICarritoService {

    private final CarritoRepository carritoRepository;
    private final CatalogoPort catalogoPort;
    private final CatalogoProjectionRepository projectionRepository;

    public CarritoService(
            CarritoRepository carritoRepository,
            CatalogoPort catalogoPort,
            CatalogoProjectionRepository projectionRepository) {
        this.carritoRepository = carritoRepository;
        this.catalogoPort = catalogoPort;
        this.projectionRepository = projectionRepository;
    }

    @Override
    @Transactional
    public void agregarAlCarrito(String ownerSubject, Long peliculaId) {
        PeliculaCatalogoDTO pelicula = catalogoPort.consultarPelicula(peliculaId)
                .orElseThrow(() -> new NoSuchElementException("No existe película con id " + peliculaId));
        Carrito carrito = carritoRepository.findByOwnerSubject(ownerSubject)
                .orElseGet(() -> new Carrito(ownerSubject));
        carrito.agregarPelicula(pelicula);
        carritoRepository.save(carrito);
    }

    @Override
    @Transactional
    public CarritoDTO obtenerCarrito(String ownerSubject, ClienteCarritoDTO cliente) {
        return carritoRepository.findByOwnerSubject(ownerSubject)
                .map(carrito -> {
                    projectionRepository.findAllById(carrito.cantidadesPorPelicula().keySet())
                            .forEach(carrito::aplicarProyeccion);
                    carritoRepository.save(carrito);
                    return carrito.toDTO(Map.of(), cliente);
                })
                .orElseGet(() -> carritoRepository.save(new Carrito(ownerSubject))
                        .toDTO(Map.of(), cliente));
    }

    @Override
    @Transactional
    public void eliminarProductoDelCarrito(Long itemCarritoId, String ownerSubject) {
        Carrito carrito = obtenerCarritoPersistido(ownerSubject);
        carrito.quitarItem(itemCarritoId);
        carritoRepository.save(carrito);
    }

    @Override
    @Transactional
    public void vaciarCarrito(String ownerSubject) {
        carritoRepository.findByOwnerSubject(ownerSubject).ifPresent(carrito -> {
            carrito.vaciar();
            carritoRepository.save(carrito);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public int cantidadProductosDelCarrito(String ownerSubject) {
        return carritoRepository.findByOwnerSubject(ownerSubject)
                .map(Carrito::cantidadTotalProductos)
                .orElse(0);
    }

    @Override
    @Transactional(readOnly = true)
    public Double sumaTotalCompra(String ownerSubject) {
        return carritoRepository.findByOwnerSubject(ownerSubject)
                .map(carrito -> carrito.calcularTotal(consultarProyeccionesLocales(carrito)))
                .orElse(0.0);
    }

    private Carrito obtenerCarritoPersistido(String ownerSubject) {
        return carritoRepository.findByOwnerSubject(ownerSubject)
                .orElseThrow(() -> new IllegalStateException("El carrito está vacío."));
    }

    private Map<Long, PeliculaCatalogoDTO> consultarProyecciones(Carrito carrito) {
        return carrito.cantidadesPorPelicula().keySet().stream()
                .map(peliculaId -> catalogoPort.consultarPelicula(peliculaId)
                        .map(pelicula -> Map.entry(peliculaId, pelicula))
                        .orElse(null))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));
    }

    private Map<Long, PeliculaCatalogoDTO> consultarProyeccionesLocales(Carrito carrito) {
        return projectionRepository.findAllById(carrito.cantidadesPorPelicula().keySet()).stream()
                .filter(projection -> projection.titulo() != null)
                .collect(Collectors.toMap(
                        projection -> projection.peliculaId(),
                        projection -> projection.toDTO(),
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));
    }
}
