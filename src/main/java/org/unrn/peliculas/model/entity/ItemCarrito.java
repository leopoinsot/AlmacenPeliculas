package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;

import java.time.LocalDateTime;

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
        return this.pelicula != null
                && this.pelicula.equals(pelicula);
    }

    public boolean tieneId(Long id) {
        return this.id != null && this.id.equals(id);
    }

    public Pelicula pelicula() {
        return this.pelicula;
    }

    public Long id() {
        return this.id;
    }

    public ItemCarritoDTO toDTO() {
        if (this.pelicula == null) {
            throw new IllegalStateException(
                    "El ítem del carrito no tiene una película asociada."
            );
        }

        LocalDateTime fechaConsulta = LocalDateTime.now();

        return new ItemCarritoDTO(
                this.id,
                this.pelicula.toDTO(),
                this.pelicula.precio(),
                this.pelicula.precioConDescuento(fechaConsulta)
        );
    }
}