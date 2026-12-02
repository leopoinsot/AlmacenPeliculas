package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemCarritoTest {

    @Test
    void itemExponePeliculaYSeConvierteADTO() {
        Pelicula pelicula = new Pelicula("Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Actor")), List.of(new Director("Director")), Formato.DVD, Genero.Accion, "Sinopsis",
                "Nuevo", "chica.jpg", "grande.jpg", 75.0, 3);
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));
        ItemCarrito item = new ItemCarrito(carrito, pelicula);

        assertThat(item.pelicula()).isSameAs(pelicula);
        assertThat(item.esDePelicula(pelicula)).isTrue();
        assertThat(item.tieneId(1L)).isFalse();
        assertThat(item.toDTO()).isEqualTo(new ItemCarritoDTO(null, pelicula.toDTO()));
    }

    @Test
    void itemComparaLaPeliculaPorIgualdadDelObjeto() {
        Pelicula pelicula = pelicula();
        Pelicula otraPelicula = pelicula();
        ItemCarrito item = new ItemCarrito(
                new Carrito(new Cliente("Ana", "Pérez", "ana@example.com")), pelicula);

        assertThat(item.esDePelicula(otraPelicula)).isFalse();
    }

    @Test
    void tieneId_devuelveTrueSoloParaElIdentificadorAsignado() throws ReflectiveOperationException {
        ItemCarrito item = new ItemCarrito(
                new Carrito(new Cliente("Ana", "Pérez", "ana@example.com")), pelicula());
        Field id = ItemCarrito.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(item, 9L);

        assertThat(item.toDTO().idItemCarrito()).isEqualTo(9L);
        assertThat(item.tieneId(9L)).isTrue();
        assertThat(item.tieneId(8L)).isFalse();
    }

    @Test
    void toDTO_sinPeliculaLanzaIllegalStateException() {
        ItemCarrito item = new ItemCarrito(
                new Carrito(new Cliente("Ana", "Pérez", "ana@example.com")), null);

        assertThatThrownBy(item::toDTO)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("El ítem del carrito no tiene una película asociada.");
    }

    private static Pelicula pelicula() {
        return new Pelicula("Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 75.0, 3);
    }
}
