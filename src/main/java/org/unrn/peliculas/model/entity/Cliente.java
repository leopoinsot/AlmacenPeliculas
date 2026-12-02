package org.unrn.peliculas.model.entity;
import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteDTO;
import java.util.ArrayList;
import java.util.Collections;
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

    @Column(name = "keycloak_subject", unique = true)
    private String keycloakSubject;

    @OneToOne(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private Carrito carrito;

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Compra> compras = new ArrayList<>();

    protected Cliente() {
    }

    public Cliente(String nombre, String apellido, String email) {
        validarDatos(nombre, apellido, email);
        this.nombre = nombre.trim();
        this.apellido = apellido.trim();
        this.email = email.trim();
        this.carrito = new Carrito(this);
    }

    private void validarDatos(String nombre, String apellido, String email) {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre es obligatorio.");
        if (apellido == null || apellido.isBlank()) throw new IllegalArgumentException("El apellido es obligatorio.");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("El email es obligatorio.");
    }

    public void agregarAlCarrito(Pelicula pelicula) {
        obtenerOCrearCarrito().agregarPelicula(pelicula);
    }

    public void quitarProductoDelCarrito(Long itemCarritoId) {
        if (carrito != null) {
            carrito.quitarItem(itemCarritoId);
        }
    }

    public Compra confirmarCompra() {
        var compra = obtenerOCrearCarrito().generarCompra();
        this.compras.add(compra);
        return compra;
    }

    public int cantidadProductosEnCarrito() {
        return carrito == null ? 0 : carrito.cantidadTotalProductos();
    }

    public Long id() {
        return id;
    }

    public void vincularIdentidadKeycloak(String subject) {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("La identidad de Keycloak es obligatoria.");
        }
        if (this.keycloakSubject != null && !this.keycloakSubject.equals(subject)) {
            throw new IllegalStateException("El cliente ya está vinculado a otra identidad.");
        }
        this.keycloakSubject = subject;
    }

    public CarritoDTO carrito() {
        return carrito == null ? null : carrito.toDTO();
    }

    public double sumaTotalCarrito() {
        return carrito == null ? 0.0 : carrito.calcularTotal();
    }

    public List<Compra> compras() {
        return Collections.unmodifiableList(this.compras);
    }

    ClienteDTO toResumenDTO() {
        return new ClienteDTO(this.id, this.nombre, this.apellido, this.email, null, List.of());
    }

    public ClienteDTO toDTO() {
        return new ClienteDTO(
                this.id,
                this.nombre,
                this.apellido,
                this.email,
                this.carrito == null ? null : this.carrito.toDTO(),
                this.compras.stream().map(Compra::toDTO).toList()
        );
    }

    private Carrito obtenerOCrearCarrito() {
        if (carrito == null) {
            carrito = new Carrito(this);
        }
        return carrito;
    }
}