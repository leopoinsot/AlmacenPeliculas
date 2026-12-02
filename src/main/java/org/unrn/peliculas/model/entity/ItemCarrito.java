package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "items_carrito")
public class ItemCarrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "carrito_id")
    private Carrito carrito;

    @ManyToOne
    @JoinColumn(name = "pelicula_id")
    private Pelicula pelicula;

    protected ItemCarrito() {
        // Constructor requerido por JPA
    }

    public ItemCarrito(Carrito carrito, Pelicula pelicula) {
        this.carrito = carrito;
        this.pelicula = pelicula;
    }

    public boolean esDePelicula(Pelicula pelicula) {
        Objects.requireNonNull(pelicula, "La película no puede ser nula.");
        return this.pelicula.equals(pelicula);
    }

    public boolean tieneId(Long id) {
        return this.id != null && this.id.equals(id);
    }

    public boolean tieneStockSuficiente(int cantidadRequerida) {
        return this.pelicula.tieneStockSuficiente(cantidadRequerida);
    }

    public Double precio(){
        return pelicula.precio();
    }

    public Pelicula pelicula() {
        return this.pelicula;
    }

    public DetalleCompra procesarCompra(Compra compra, int cantidad, LocalDateTime fechaCompra) {
        this.pelicula.reducirStock(cantidad);
        double precioUnitario = this.pelicula.precioConDescuento(fechaCompra);
        return new DetalleCompra(compra, this.pelicula, cantidad, precioUnitario);
    }

    public double calcularDescuentoTotal(int cantidad, LocalDateTime fechaCompra) {
        double descuentoUnitario = this.pelicula.precio() - this.pelicula.precioConDescuento(fechaCompra);
        return descuentoUnitario * cantidad;
    }

    public ItemCarritoDTO toDTO() {
        if (this.pelicula == null) {
            throw new IllegalStateException("El ítem del carrito no tiene una película asociada.");
        }
        return new ItemCarritoDTO(
                this.id,
                this.pelicula.toDTO()
        );
    }
}