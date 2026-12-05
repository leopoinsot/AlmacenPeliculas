package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteCarritoDTO;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.*;

@Entity
@Table(name = "carritos")
public class Carrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_subject", nullable = false, unique = true)
    private String ownerSubject;

    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemCarrito> items = new ArrayList<>();

    protected Carrito() {
        // Constructor requerido por JPA
    }

    public Carrito(String ownerSubject) {
        if (ownerSubject == null || ownerSubject.isBlank()) {
            throw new IllegalArgumentException("El subject del usuario es obligatorio.");
        }
        this.ownerSubject = ownerSubject;
    }

    public void agregarPelicula(PeliculaCatalogoDTO pelicula) {
        if (pelicula == null) {
            throw new IllegalArgumentException("La proyección de película no puede ser nula.");
        }

        var cantidadEnCarrito = cantidadDeVecesQueSeEncuentraEnElCarrito(pelicula.idPelicula());

        if (pelicula.stock() < cantidadEnCarrito + 1) {
            throw new IllegalStateException("No hay suficiente stock disponible para agregar otra unidad de esta película.");
        }
        var nuevoItem = new ItemCarrito(this, pelicula);
        items.add(nuevoItem);
    }

    private int cantidadDeVecesQueSeEncuentraEnElCarrito(Long peliculaId) {
        return (int) items.stream()
                .filter(item -> item.esDePelicula(peliculaId))
                .count();
    }

    public void quitarItem(Long itemCarritoId) {

        var itemCarrito = items.stream()
                .filter(i -> i.tieneId(itemCarritoId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        "El ítem no se encuentra en el carrito."
                ));

        items.remove(itemCarrito);
    }

    public boolean estaVacio() {
        return items.isEmpty();
    }

    public int cantidadTotalProductos() {
        return items.size();
    }

    public Double calcularTotal() {
        return items.stream()
                .mapToDouble(item -> item.precio())
                .sum();
    }

    public Double calcularTotal(Map<Long, PeliculaCatalogoDTO> proyecciones) {
        return items.stream()
                .mapToDouble(item -> {
                    PeliculaCatalogoDTO pelicula = proyecciones.get(item.peliculaId());
                    return pelicula == null ? item.precio() : pelicula.precio();
                })
                .sum();
    }

    public void vaciar() {
        items.clear();
    }

    public Map<Long, Integer> cantidadesPorPelicula() {
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        items.forEach(item -> cantidades.merge(item.peliculaId(), 1, Integer::sum));
        return Collections.unmodifiableMap(cantidades);
    }

    public void actualizarProyeccion(Long peliculaId, PeliculaCatalogoDTO pelicula) {
        items.stream()
                .filter(item -> item.esDePelicula(peliculaId))
                .forEach(item -> item.actualizarSnapshot(pelicula));
    }

    public void aplicarProyeccion(CatalogoProjection projection) {
        items.stream().filter(item -> item.esDePelicula(projection.peliculaId()))
                .forEach(item -> item.aplicarProyeccion(projection));
    }

    public String id() {
        return this.id != null ? this.id.toString() : null;
    }

    public String ownerSubject() {
        return ownerSubject;
    }

    public List<ItemCarrito> items() {
        return this.items;
    }

    public CarritoDTO toDTO(
            Map<Long, PeliculaCatalogoDTO> proyecciones,
            ClienteCarritoDTO cliente) {

       var itemDTOs = this.items.stream()
                .map(item -> item.toDTO(proyecciones.get(item.peliculaId())))
                .toList();

        return new CarritoDTO(
                this.id,
                cliente,
                itemDTOs
        );
    }
}