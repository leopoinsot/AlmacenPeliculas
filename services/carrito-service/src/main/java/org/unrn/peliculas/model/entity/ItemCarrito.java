package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.Objects;

@Entity
@Table(name = "items_carrito")
public class ItemCarrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "carrito_id", nullable = false)
    private Carrito carrito;

    @Column(name = "pelicula_id", nullable = false)
    private Long peliculaId;

    @Embedded
    private PeliculaSnapshot peliculaSnapshot;

    protected ItemCarrito() {
    }

    public ItemCarrito(Carrito carrito, PeliculaCatalogoDTO pelicula) {
        this.carrito = Objects.requireNonNull(carrito, "El carrito es obligatorio.");
        actualizarSnapshot(pelicula);
    }

    public boolean esDePelicula(Long id) {
        return this.peliculaId != null && this.peliculaId.equals(id);
    }

    public boolean tieneId(Long id) {
        return this.id != null && this.id.equals(id);
    }

    public Double precio() {
        return this.peliculaSnapshot.precio();
    }

    public Long peliculaId() {
        return peliculaId;
    }

    public void actualizarSnapshot(PeliculaCatalogoDTO pelicula) {
        if (pelicula == null || pelicula.idPelicula() == null) {
            throw new IllegalArgumentException("La proyección debe identificar una película.");
        }
        if (peliculaId != null && !peliculaId.equals(pelicula.idPelicula())) {
            throw new IllegalArgumentException("No se puede cambiar la película de un ítem existente.");
        }
        this.peliculaId = pelicula.idPelicula();
        this.peliculaSnapshot = new PeliculaSnapshot(pelicula);
    }

    public void aplicarProyeccion(CatalogoProjection projection) {
        if (projection == null || !esDePelicula(projection.peliculaId())) {
            return;
        }
        peliculaSnapshot.aplicarPresentacion(projection);
        peliculaSnapshot.aplicarStock(projection);
    }

    public ItemCarritoDTO toDTO(PeliculaCatalogoDTO proyeccionActual) {
        PeliculaCatalogoDTO detalle = proyeccionActual == null
                ? peliculaSnapshot.toDTO(peliculaId)
                : proyeccionActual;
        return new ItemCarritoDTO(this.id, detalle);
    }
}
