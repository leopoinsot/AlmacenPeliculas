package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.List;

@Entity
@Table(name = "catalogo_projection")
public class CatalogoProjection {

    @Id
    @Column(name = "pelicula_id")
    private Long peliculaId;

    private String titulo;
    private String imagenChica;
    private Boolean activo;
    private Long precioCacheMinor;
    private String moneda;
    private Integer stockDisponible;
    private long peliculaVersion;
    private long stockVersion;

    protected CatalogoProjection() {
    }

    public CatalogoProjection(Long peliculaId) {
        this.peliculaId = peliculaId;
    }

    public boolean aplicarPelicula(
            String titulo,
            String imagenChica,
            boolean activo,
            long precioCacheMinor,
            String moneda,
            long version) {
        if (version <= peliculaVersion) {
            return false;
        }
        if (titulo != null) {
            this.titulo = titulo;
        }
        if (imagenChica != null) {
            this.imagenChica = imagenChica;
        }
        this.activo = activo;
        if (precioCacheMinor >= 0) {
            this.precioCacheMinor = precioCacheMinor;
        }
        if (moneda != null) {
            this.moneda = moneda;
        }
        this.peliculaVersion = version;
        return true;
    }

    public boolean aplicarPelicula(
            String titulo,
            String imagenChica,
            boolean activo,
            Long precioCacheMinor,
            String moneda,
            long version) {
        return aplicarPelicula(titulo, imagenChica, activo,
                precioCacheMinor == null ? -1 : precioCacheMinor, moneda, version);
    }

    public boolean aplicarStock(int stockDisponible, long version) {
        if (version <= stockVersion) {
            return false;
        }
        this.stockDisponible = stockDisponible;
        this.stockVersion = version;
        return true;
    }

    public boolean aplicarEliminacion(long version) {
        return aplicarPelicula(null, null, false, -1, null, version);
    }

    public Long peliculaId() {
        return peliculaId;
    }

    public String titulo() {
        return titulo;
    }

    public String imagenChica() {
        return imagenChica;
    }

    public Boolean activo() {
        return activo;
    }

    public Long precioCacheMinor() {
        return precioCacheMinor;
    }

    public String moneda() {
        return moneda;
    }

    public Integer stockDisponible() {
        return stockDisponible;
    }

    public long peliculaVersion() {
        return peliculaVersion;
    }

    public long stockVersion() {
        return stockVersion;
    }

    public PeliculaCatalogoDTO toDTO() {
        return new PeliculaCatalogoDTO(
                peliculaId,
                titulo,
                null,
                List.of(),
                List.of(),
                null,
                null,
                null,
                null,
                imagenChica,
                null,
                precioCacheMinor == null ? null : precioCacheMinor / 100.0,
                precioCacheMinor == null ? null : precioCacheMinor / 100.0,
                stockDisponible == null ? 0 : stockDisponible
        );
    }
}
