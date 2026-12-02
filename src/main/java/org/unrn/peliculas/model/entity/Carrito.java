package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;

import java.util.*;
import java.time.LocalDateTime;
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

        var cantidadEnCarrito = cantidadDeVecesQueSeEncuentraEnElCarrito(pelicula);

        // Validamos que al agregar una más no superemos el stock disponible para la pelicula
        if (!pelicula.tieneStockSuficiente(cantidadEnCarrito + 1)) {
            throw new IllegalStateException("No hay suficiente stock disponible para agregar otra unidad de esta película.");
        }
        var nuevoItem = new ItemCarrito(this, pelicula);
        items.add(nuevoItem);
    }

    private int cantidadDeVecesQueSeEncuentraEnElCarrito(Pelicula pelicula){
        return (int) items.stream()
                .filter(item -> item.esDePelicula(pelicula))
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

    public Compra generarCompra() {
        if (estaVacio()) {
            throw new IllegalStateException("El carrito está vacío.");
        }
        validarStockDisponible();

        LocalDateTime fechaCompra = LocalDateTime.now();
        var compra = new Compra(this.cliente);
        var descuentoTotal = 0.0;
        List<Pelicula> peliculasProcesadas = new ArrayList<>();

        for (var item : items) {
            var pelicula = item.pelicula();
            if (!peliculasProcesadas.contains(pelicula)) {
                peliculasProcesadas.add(pelicula);

                var cantidad = cantidadDeVecesQueSeEncuentraEnElCarrito(pelicula);
                DetalleCompra detalle = item.procesarCompra(compra, cantidad, fechaCompra);
                compra.agregarDetalle(detalle);
                descuentoTotal += item.calcularDescuentoTotal(cantidad, fechaCompra);
            }
        }

        compra.registrarDescuento(descuentoTotal);
        items.clear();
        return compra;
    }

    private void validarStockDisponible() {
        for (ItemCarrito item : items) {
            int cantidad = cantidadDeVecesQueSeEncuentraEnElCarrito(item.pelicula());
            if (!item.tieneStockSuficiente(cantidad)) {
                throw new IllegalStateException("No hay stock suficiente para alguna de las películas del carrito.");
            }
        }
    }

    public String id() {
        return this.id != null ? this.id.toString() : null;
    }

    public List<ItemCarrito> items() {
        return this.items;
    }

    public CarritoDTO toDTO() {

       var itemDTOs = this.items.stream()
                .map(ItemCarrito::toDTO)
                .toList();

        var clienteDTO = this.cliente == null ? null : this.cliente.toResumenDTO();

        return new CarritoDTO(
                this.id,
                clienteDTO,
                itemDTOs
        );
    }
}