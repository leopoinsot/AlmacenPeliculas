package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.CompraDTO;
import org.unrn.peliculas.model.dto.DetalleCompraDTO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;
    private Double total;
    private Double descuentoAplicado;

    @ManyToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleCompra> detalles = new ArrayList<>();

    protected Compra() {
        // Constructor requerido por JPA
    }

    public Compra(Cliente cliente) {
        this.cliente = cliente;
        this.fecha = LocalDateTime.now();
        this.descuentoAplicado = 0.0;
        this.total = 0.0;
    }

    public void agregarDetalle(DetalleCompra detalle) {
        this.detalles.add(detalle);
        recalcularTotal();
    }

    public void registrarDescuento(double descuentoAplicado) {
        this.descuentoAplicado = descuentoAplicado;
    }

    private void recalcularTotal() {
        this.total = this.detalles.stream().mapToDouble(DetalleCompra::subtotal).sum();
    }

    public String id() {
        return this.id != null ? this.id.toString() : null;
    }

    public LocalDateTime fecha() {
        return this.fecha;
    }

    public Double total() {
        return this.total;
    }

    public Double descuentoAplicado() {
        return this.descuentoAplicado;
    }

    public List<DetalleCompra> detalles() {
        return this.detalles;
    }

    public CompraDTO toDTO() {
        List<DetalleCompraDTO> detalleDTOs = this.detalles.stream()
                .map(DetalleCompra::toDTO)
                .toList();

        Long clienteId = (this.cliente != null && this.cliente.id() != null)
                ? Long.valueOf(this.cliente.id())
                : null;

        return new CompraDTO(
                this.id != null ? this.id : null,
                this.fecha,
                this.total,
                this.descuentoAplicado,
                clienteId,
                detalleDTOs
        );
    }
}