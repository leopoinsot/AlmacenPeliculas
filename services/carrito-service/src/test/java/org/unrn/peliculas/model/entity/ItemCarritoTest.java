package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemCarritoTest {

    @Test
    void itemGuardaIdentificadorYSnapshotDeCatalogo() {
        PeliculaCatalogoDTO pelicula = pelicula(1L);
        ItemCarrito item = new ItemCarrito(new Carrito("subject"), pelicula);

        assertThat(item.peliculaId()).isEqualTo(1L);
        assertThat(item.toDTO(null).pelicula()).isEqualTo(pelicula);
    }

    @Test
    void snapshotNoPuedeCambiarLaIdentidadDeLaPelicula() {
        ItemCarrito item = new ItemCarrito(new Carrito("subject"), pelicula(1L));

        assertThatThrownBy(() -> item.actualizarSnapshot(pelicula(2L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No se puede cambiar la película de un ítem existente.");
    }

    private static PeliculaCatalogoDTO pelicula(Long id) {
        return new PeliculaCatalogoDTO(id, "Matrix", null, List.of(), List.of(),
                "DVD", "Accion", "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 75.0, 75.0, 3);
    }
}
