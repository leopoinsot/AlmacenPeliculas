package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class StockReservationLine {

    @Column(name = "pelicula_id", nullable = false)
    private Long peliculaId;

    @Column(nullable = false)
    private int cantidad;

    protected StockReservationLine() {
    }

    public StockReservationLine(Long peliculaId, int cantidad) {
        this.peliculaId = peliculaId;
        this.cantidad = cantidad;
    }

    public Long peliculaId() {
        return peliculaId;
    }

    public int cantidad() {
        return cantidad;
    }
}
