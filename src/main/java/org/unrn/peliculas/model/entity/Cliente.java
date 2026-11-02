package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.CarritoDTO;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String apellido;
    private String email;

    @OneToOne(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private Carrito carrito;

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Compra> compras = new ArrayList<>();

    protected Cliente() {
        // Constructor requerido por JPA
    }

    public Cliente(String nombre, String apellido, String email) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.carrito = new Carrito(this);
    }

    public void agregarAlCarrito(Pelicula pelicula) {
        if (this.carrito == null) {
            this.carrito = new Carrito(this);
        }
        this.carrito.agregarPelicula(pelicula);
    }

    public void quitarProductoDelCarrito(Long itemCarritoId) {
        if (this.carrito != null) {
            this.carrito.quitarItem(itemCarritoId);
        }
    }

    public Compra confirmarCompra() {
        Compra compra = this.carrito.generarCompra();
        this.compras.add(compra);
        return compra;
    }

    public String id() {
        return this.id != null ? this.id.toString() : null;
    }

    public int cantidadProductosEnCarrito() {
        return this.carrito != null ? this.carrito.cantidadTotalProductos() : 0;
    }

    public Double sumaTotalCarrito() {
        return this.carrito != null ? this.carrito.calcularTotal() : 0.0;
    }

    public CarritoDTO carrito(){
        return carrito.toDTO();
    }
}