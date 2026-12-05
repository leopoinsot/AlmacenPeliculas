package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Lob;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.time.LocalDate;
import java.util.List;

@Embeddable
public class PeliculaSnapshot {

    @Column(name = "snapshot_titulo")
    private String titulo;

    @Column(name = "snapshot_fecha_salida")
    private LocalDate fechaSalida;

    @Column(name = "snapshot_formato")
    private String formato;

    @Column(name = "snapshot_genero")
    private String genero;

    @Column(name = "snapshot_sinopsis", length = 10000)
    private String sinopsis;

    @Column(name = "snapshot_condicion")
    private String condicion;

    @Lob
    @Column(name = "snapshot_imagen_chica")
    private String imagenChica;

    @Lob
    @Column(name = "snapshot_imagen_grande")
    private String imagenGrande;

    @Column(name = "snapshot_precio")
    private Double precio;

    @Column(name = "snapshot_precio_con_descuento")
    private Double precioUnitarioConDescuento;

    @Column(name = "snapshot_stock")
    private Integer stock;

    @Column(name = "snapshot_pelicula_version")
    private long peliculaVersion = -1;

    @Column(name = "snapshot_stock_version")
    private long stockVersion = -1;

    protected PeliculaSnapshot() {
    }

    public PeliculaSnapshot(PeliculaCatalogoDTO pelicula) {
        if (pelicula == null || pelicula.idPelicula() == null) {
            throw new IllegalArgumentException("La proyección debe identificar una película.");
        }
        this.titulo = pelicula.titulo();
        this.fechaSalida = pelicula.fechaSalida();
        this.formato = pelicula.formato();
        this.genero = pelicula.genero();
        this.sinopsis = pelicula.sinopsis();
        this.condicion = pelicula.condicion();
        this.imagenChica = pelicula.imagenChica();
        this.imagenGrande = pelicula.imagenGrande();
        this.precio = pelicula.precio();
        this.precioUnitarioConDescuento = pelicula.precioUnitarioConDescuento();
        this.stock = pelicula.stock();
    }

    public PeliculaCatalogoDTO toDTO(Long peliculaId) {
        return new PeliculaCatalogoDTO(
                peliculaId,
                titulo,
                fechaSalida,
                List.of(),
                List.of(),
                formato,
                genero,
                sinopsis,
                condicion,
                imagenChica,
                imagenGrande,
                precio,
                precioUnitarioConDescuento,
                stock == null ? 0 : stock
        );
    }

    public Double precio() {
        return precio;
    }

    public Double precioUnitarioConDescuento() {
        return precioUnitarioConDescuento;
    }

    public Integer stock() {
        return stock;
    }

    public void aplicarPresentacion(CatalogoProjection projection) {
        if (projection.peliculaVersion() <= peliculaVersion || projection.peliculaVersion() <= 0) {
            return;
        }
        this.titulo = projection.titulo();
        this.imagenChica = projection.imagenChica();
        this.precio = projection.precioCacheMinor() == null
                ? precio
                : projection.precioCacheMinor() / 100.0;
        this.precioUnitarioConDescuento = this.precio;
        this.peliculaVersion = projection.peliculaVersion();
    }

    public void aplicarStock(CatalogoProjection projection) {
        if (projection.stockVersion() <= stockVersion
                || projection.stockDisponible() == null
                || projection.stockVersion() <= 0) {
            return;
        }
        this.stock = projection.stockDisponible();
        this.stockVersion = projection.stockVersion();
    }

    public long peliculaVersion() {
        return peliculaVersion;
    }

    public long stockVersion() {
        return stockVersion;
    }
}
