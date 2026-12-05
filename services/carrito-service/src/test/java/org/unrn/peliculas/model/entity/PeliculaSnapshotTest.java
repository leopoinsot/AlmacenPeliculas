package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeliculaSnapshotTest {

    @Test
    void validaLaIdentidadDeCatalogoYPermiteSnapshotInicial() {
        assertThatThrownBy(() -> new PeliculaSnapshot(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PeliculaSnapshot(pelicula(null, 10.0, 3)))
                .isInstanceOf(IllegalArgumentException.class);

        PeliculaSnapshot snapshot = new PeliculaSnapshot(pelicula(7L, 10.0, 3));
        assertThat(snapshot.toDTO(7L).titulo()).isEqualTo("Film");
        assertThat(snapshot.toDTO(7L).stock()).isEqualTo(3);
    }

    @Test
    void aplicaSoloVersionesNuevasDeCatalogoYStock() {
        PeliculaSnapshot snapshot = new PeliculaSnapshot(pelicula(7L, 10.0, 3));
        CatalogoProjection projection = new CatalogoProjection(7L);

        snapshot.aplicarPresentacion(projection);
        snapshot.aplicarStock(projection);
        assertThat(snapshot.peliculaVersion()).isEqualTo(-1);
        assertThat(snapshot.stockVersion()).isEqualTo(-1);

        projection.aplicarPelicula("Updated", "new.jpg", true, (Long) null, "ARS", 1);
        projection.aplicarStock(8, 1);
        snapshot.aplicarPresentacion(projection);
        snapshot.aplicarStock(projection);
        assertThat(snapshot.toDTO(7L).titulo()).isEqualTo("Updated");
        assertThat(snapshot.precio()).isEqualTo(10.0);
        assertThat(snapshot.stock()).isEqualTo(8);

        projection.aplicarPelicula("Stale", null, true, 1L, null, 1);
        projection.aplicarStock(2, 1);
        snapshot.aplicarPresentacion(projection);
        snapshot.aplicarStock(projection);
        assertThat(snapshot.toDTO(7L).titulo()).isEqualTo("Updated");
        assertThat(snapshot.stock()).isEqualTo(8);
    }

    private static PeliculaCatalogoDTO pelicula(Long id, double price, int stock) {
        return new PeliculaCatalogoDTO(id, "Film", null, List.of(), List.of(),
                "DVD", "Drama", "About", "New", "small.jpg", "large.jpg", price, price, stock);
    }
}
