package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CarritoTest {

    @Test
    void validaDatosDeEntradaYActualizaProyeccionesLocales() {
        assertThatThrownBy(() -> new Carrito(" "))
                .isInstanceOf(IllegalArgumentException.class);
        Carrito carrito = new Carrito("user-subject");
        assertThatThrownBy(() -> carrito.agregarPelicula(null))
                .isInstanceOf(IllegalArgumentException.class);

        carrito.agregarPelicula(pelicula(1L, 3, 100.0));
        carrito.agregarPelicula(pelicula(2L, 3, 50.0));
        assertThat(carrito.calcularTotal()).isEqualTo(150.0);
        assertThat(carrito.calcularTotal(Map.of(1L, pelicula(1L, 3, 125.0))))
                .isEqualTo(175.0);
        carrito.actualizarProyeccion(1L, pelicula(1L, 3, 125.0));
        carrito.aplicarProyeccion(new CatalogoProjection(99L));
        assertThat(carrito.items().get(0).precio()).isEqualTo(125.0);
        assertThat(carrito.toDTO(Map.of(), null).items()).hasSize(2);
        assertThat(carrito.id()).isNull();
    }

    @Test
    void eliminaElItemPropioYExponeUnaVistaInmutableDeCantidades() throws ReflectiveOperationException {
        Carrito carrito = new Carrito("user-subject");
        carrito.agregarPelicula(pelicula(1L, 2, 100.0));
        setField(carrito.items().get(0), "id", 1L);
        assertThatThrownBy(() -> carrito.cantidadesPorPelicula().put(2L, 1))
                .isInstanceOf(UnsupportedOperationException.class);

        carrito.quitarItem(1L);

        assertThat(carrito.estaVacio()).isTrue();
        assertThat(carrito.calcularTotal(Map.of())).isZero();
    }

    @Test
    void agregarValidaDisponibilidadYConservaUnaProyeccionPorItem() {
        Carrito carrito = new Carrito("user-subject");
        PeliculaCatalogoDTO pelicula = pelicula(1L, 2, 100.0);

        carrito.agregarPelicula(pelicula);
        carrito.agregarPelicula(pelicula);

        assertThat(carrito.cantidadTotalProductos()).isEqualTo(2);
        assertThat(carrito.calcularTotal()).isEqualTo(200.0);
        assertThat(carrito.cantidadesPorPelicula()).containsEntry(1L, 2);
        assertThatThrownBy(() -> carrito.agregarPelicula(pelicula))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No hay suficiente stock");
    }

    @Test
    void quitarItemNoPermiteEliminarUnItemDeOtroCarrito() throws ReflectiveOperationException {
        Carrito propio = new Carrito("user-a");
        Carrito ajeno = new Carrito("user-b");
        propio.agregarPelicula(pelicula(1L, 2, 100.0));
        ajeno.agregarPelicula(pelicula(2L, 2, 50.0));
        setField(ajeno.items().get(0), "id", 42L);

        assertThatThrownBy(() -> propio.quitarItem(42L))
                .isInstanceOf(NoSuchElementException.class);
        assertThat(propio.cantidadTotalProductos()).isEqualTo(1);
    }

    @Test
    void refrescaPrecioYProyeccionActual() {
        Carrito carrito = new Carrito("user-subject");
        carrito.agregarPelicula(pelicula(1L, 3, 100.0));
        PeliculaCatalogoDTO actual = pelicula(1L, 3, 125.0);
        carrito.actualizarProyeccion(1L, actual);

        assertThat(carrito.calcularTotal(Map.of(1L, actual))).isEqualTo(125.0);
        assertThat(carrito.items().get(0).toDTO(actual).pelicula()).isSameAs(actual);
    }

    private static PeliculaCatalogoDTO pelicula(Long id, int stock, double precio) {
        return new PeliculaCatalogoDTO(id, "Matrix", null, List.of(), List.of(),
                "DVD", "Accion", "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", precio, precio, stock);
    }

    private static void setField(Object target, String name, Object value) throws ReflectiveOperationException {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
