package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalogo_sequences")
public class CatalogoSequence {

    @Id
    @Column(name = "pelicula_id")
    private Long peliculaId;

    @Column(name = "pelicula_version", nullable = false)
    private long peliculaVersion;

    @Column(name = "stock_version", nullable = false)
    private long stockVersion;

    protected CatalogoSequence() {
    }

    public CatalogoSequence(Long peliculaId) {
        this.peliculaId = peliculaId;
    }

    public long incrementarPeliculaVersion() {
        return ++peliculaVersion;
    }

    public long incrementarStockVersion() {
        return ++stockVersion;
    }
}
