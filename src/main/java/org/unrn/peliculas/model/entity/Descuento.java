package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "descuentos")
public class Descuento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private Double montoADescontar; // O porcentaje según definan
    private Boolean publicado;

    @OneToMany(mappedBy = "descuento")
    private List<Pelicula> peliculas;

    public Descuento() {}

    public Descuento(LocalDateTime fechaInicio, LocalDateTime fechaFin,
                     Double montoADescontar, Boolean publicado) {
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.montoADescontar = montoADescontar;
        this.publicado = publicado;
    }

    public boolean estaVigente(LocalDateTime fecha) {
        return Boolean.TRUE.equals(publicado)
                && montoADescontar != null
                && montoADescontar > 0
                && fechaInicio != null
                && fechaFin != null
                && !fecha.isBefore(fechaInicio)
                && !fecha.isAfter(fechaFin);
    }

    public double montoAplicable(double precio, LocalDateTime fecha) {
        if (precio <= 0 || !estaVigente(fecha)) {
            return 0;
        }
        return Math.min(precio, montoADescontar);
    }

    public Long id() {
        return id;
    }

    public LocalDateTime fechaInicio() {
        return fechaInicio;
    }

    public LocalDateTime fechaFin() {
        return fechaFin;
    }

    public Double montoADescontar() {
        return montoADescontar;
    }

    public Boolean publicado() {
        return publicado;
    }

    public List<Pelicula> peliculas() {
        return peliculas;
    }
}
