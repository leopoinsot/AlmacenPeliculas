package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "descuentos")
public class Descuento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pelicula_id", nullable = false)
    private Long peliculaId;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime fechaFin;

    @Column(name = "porcentaje", nullable = false, precision = 12, scale = 8)
    private BigDecimal porcentaje;

    @Column(nullable = false)
    private boolean publicado;

    protected Descuento() {
    }

    public Descuento(
            Long peliculaId,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            BigDecimal porcentaje) {
        actualizar(peliculaId, fechaInicio, fechaFin, porcentaje);
    }

    public void actualizar(
            Long peliculaId,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            BigDecimal porcentaje) {
        if (peliculaId == null || peliculaId <= 0) {
            throw new IllegalArgumentException("El id de película debe ser positivo.");
        }
        if (fechaInicio == null || fechaFin == null || !fechaFin.isAfter(fechaInicio)) {
            throw new IllegalArgumentException("El período del descuento no es válido.");
        }
        if (porcentaje == null || porcentaje.signum() <= 0
                || porcentaje.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("El porcentaje debe ser mayor que 0 y no superar 100.");
        }
        this.peliculaId = peliculaId;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.porcentaje = porcentaje;
    }

    public void cambiarPublicado(boolean publicado, LocalDateTime ahora) {
        if (publicado && (porcentaje == null || porcentaje.signum() <= 0
                || porcentaje.compareTo(new BigDecimal("100")) > 0)) {
            throw new IllegalArgumentException("El porcentaje debe ser válido antes de publicar el descuento.");
        }
        if (publicado && fechaFin.isBefore(ahora)) {
            throw new IllegalArgumentException("No se puede publicar un descuento vencido.");
        }
        this.publicado = publicado;
    }

    public Long id() {
        return id;
    }

    public Long peliculaId() {
        return peliculaId;
    }

    public LocalDateTime fechaInicio() {
        return fechaInicio;
    }

    public LocalDateTime fechaFin() {
        return fechaFin;
    }

    public BigDecimal porcentaje() {
        return porcentaje;
    }

    public boolean publicado() {
        return publicado;
    }
}
