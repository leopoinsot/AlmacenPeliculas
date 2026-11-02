package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.DetalleCompraDTO;

@Entity
@Table(name = "detalles_compra")
public class DetalleCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer cantidad;
    private Double precioUnitario;

    @ManyToOne
    @JoinColumn(name = "compra_id")
    private Compra compra;

    @ManyToOne
    @JoinColumn(name = "pelicula_id")
    private Pelicula pelicula;

    protected DetalleCompra() {
        // Constructor requerido por JPA
    }

    public DetalleCompra(Compra compra, Pelicula pelicula, Integer cantidad, Double precioUnitario) {
        this.compra = compra;
        this.pelicula = pelicula;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    public Double subtotal() {
        return this.precioUnitario * this.cantidad;
    }

    public String id() {
        return this.id != null ? this.id.toString() : null;
    }

    public Integer cantidad() {
        return this.cantidad;
    }

    public Double precioUnitario() {
        return this.precioUnitario;
    }

    public Pelicula pelicula() {
        return this.pelicula;
    }

    public DetalleCompraDTO toDTO() {
        return new DetalleCompraDTO(
                this.id != null ? this.id : null,
                this.pelicula != null ? this.pelicula.toDTO() : null,
                this.cantidad,
                this.precioUnitario
        );
    }
}