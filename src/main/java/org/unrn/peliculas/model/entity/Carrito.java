package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;

import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Entity
@Table(name = "carritos")
public class Carrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemCarrito> items = new ArrayList<>();

    protected Carrito() {
        // Constructor requerido por JPA
    }

    public Carrito(Cliente cliente) {
        this.cliente = cliente;
    }

    public void agregarPelicula(Pelicula pelicula) {
        if (pelicula == null) {
            throw new IllegalArgumentException("La película no puede ser nula.");
        }

        // Contamos cuántas veces ya está agregada esta película en el carrito
        long cantidadEnCarrito = items.stream()
                .filter(item -> item.esDePelicula(pelicula))
                .count();

        // Validamos que al agregar una más no superemos el stock disponible
        if (!pelicula.tieneStockSuficiente((int) cantidadEnCarrito + 1)) {
            throw new IllegalStateException("No hay suficiente stock disponible para agregar otra unidad de esta película.");
        }

        ItemCarrito nuevoItem = new ItemCarrito(this, pelicula);
        items.add(nuevoItem);
    }

    public void quitarItem(Long itemCarritoId) {

        ItemCarrito item = items.stream()
                .filter(i -> i.tieneId(itemCarritoId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        "El ítem no se encuentra en el carrito."
                ));

        items.remove(item);
    }

    public boolean estaVacio() {
        return items.isEmpty();
    }

    public int cantidadTotalProductos() {
        return items.size();
    }

    public Double calcularTotal() {
        return items.stream()
                .mapToDouble(item -> item.pelicula().precio())
                .sum();
    }

    public Compra generarCompra() {
        if (estaVacio()) {
            throw new IllegalStateException("El carrito está vacío.");
        }

        // Agrupamos por película para saber cuántas unidades compró de cada título
        Map<Pelicula, Long> cantidadPorPelicula = items.stream()
                .collect(Collectors.groupingBy(ItemCarrito::pelicula, Collectors.counting()));

        // Validar stock global de cada película antes de confirmar
        for (var entry : cantidadPorPelicula.entrySet()) {
            Pelicula pelicula = entry.getKey();
            int cantidadRequerida = entry.getValue().intValue();

            if (!pelicula.tieneStockSuficiente(cantidadRequerida)) {
                throw new IllegalStateException("Stock insuficiente para la película: " + pelicula.titulo());
            }
        }

        LocalDateTime fechaCompra = LocalDateTime.now();
        Compra compra = new Compra(this.cliente);
        double descuentoTotal = 0;

        // El stock se valida completamente antes de modificarlo.
        for (var entry : cantidadPorPelicula.entrySet()) {
            Pelicula pelicula = entry.getKey();
            int cantidad = entry.getValue().intValue();

            pelicula.reducirStock(cantidad);
            double precioUnitario = pelicula.precioConDescuento(fechaCompra);
            descuentoTotal += (pelicula.precio() - precioUnitario) * cantidad;
            DetalleCompra detalle = new DetalleCompra(compra, pelicula, cantidad, precioUnitario);
            compra.agregarDetalle(detalle);
        }

        compra.registrarDescuento(descuentoTotal);
        items.clear(); // Vacía el carrito al completarse con éxito
        return compra;
    }

    public String id() {
        return this.id != null ? this.id.toString() : null;
    }

    public List<ItemCarrito> items() {
        return this.items;
    }

    public CarritoDTO toDTO() {

        List<ItemCarritoDTO> itemDTOs = this.items.stream()
                .map(ItemCarrito::toDTO)
                .toList();

        Long clienteId = (this.cliente != null && this.cliente.id() != null)
                ? Long.valueOf(this.cliente.id())
                : null;

        return new CarritoDTO(
                this.id,
                clienteId,
                itemDTOs
        );
    }
}