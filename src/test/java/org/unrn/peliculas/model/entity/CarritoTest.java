package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.CarritoDTO;
import org.unrn.peliculas.model.dto.ClienteDTO;
import org.unrn.peliculas.model.dto.ItemCarritoDTO;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CarritoTest {

    private Pelicula pelicula(String titulo, double precio, int stock) {
        return new Pelicula(titulo, LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", precio, stock);
    }

    @Test
    void carritoNuevoEstaVacioYGeneraDTO() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Carrito carrito = new Carrito(cliente);

        assertThat(carrito.estaVacio()).isTrue();
        assertThat(carrito.cantidadTotalProductos()).isZero();
        assertThat(carrito.calcularTotal()).isZero();
        assertThat(carrito.id()).isNull();
        assertThat(carrito.toDTO()).isEqualTo(new CarritoDTO(
                null, new ClienteDTO(null, "Ana", "Pérez", "ana@example.com", null, List.of()), List.of()));
    }

    @Test
    void agregarPelicula_agregaItemsIndependientesHastaAlcanzarStock() {
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));
        Pelicula pelicula = pelicula("Matrix", 100.0, 2);

        carrito.agregarPelicula(pelicula);
        carrito.agregarPelicula(pelicula);

        assertThat(carrito.estaVacio()).isFalse();
        assertThat(carrito.cantidadTotalProductos()).isEqualTo(2);
        assertThat(carrito.calcularTotal()).isEqualTo(200.0);
        assertThat(pelicula.stock()).isEqualTo(2);
    }

    @Test
    void agregarPelicula_rechazaNulaOSuperarStock() {
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));
        Pelicula pelicula = pelicula("Matrix", 100.0, 1);

        assertThatThrownBy(() -> carrito.agregarPelicula(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La película no puede ser nula.");

        carrito.agregarPelicula(pelicula);
        assertThatThrownBy(() -> carrito.agregarPelicula(pelicula))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No hay suficiente stock");
        assertThat(carrito.cantidadTotalProductos()).isEqualTo(1);
    }

    @Test
    void quitarItem_eliminaElItemIdentificado() throws ReflectiveOperationException {
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));
        carrito.agregarPelicula(pelicula("Matrix", 100.0, 2));
        ItemCarrito item = carrito.items().get(0);
        setItemId(item, 7L);

        carrito.quitarItem(7L);

        assertThat(carrito.estaVacio()).isTrue();
        assertThat(carrito.calcularTotal()).isZero();
    }

    @Test
    void quitarItem_inexistenteLanzaNoSuchElementException() {
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));

        assertThatThrownBy(() -> carrito.quitarItem(99L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("El ítem no se encuentra en el carrito.");
    }

    @Test
    void generarCompra_conCarritoVacioLanzaIllegalStateException() {
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));

        assertThatThrownBy(carrito::generarCompra)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("El carrito está vacío.");
    }

    @Test
    void generarCompra_agrupaPeliculasDescuentaStockYVaciaCarrito() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Carrito carrito = new Carrito(cliente);
        Pelicula matrix = pelicula("Matrix", 100.0, 3);
        Pelicula alien = pelicula("Alien", 50.0, 2);
        carrito.agregarPelicula(matrix);
        carrito.agregarPelicula(matrix);
        carrito.agregarPelicula(alien);

        Compra compra = carrito.generarCompra();

        assertThat(compra.detalles()).hasSize(2);
        assertThat(compra.total()).isEqualTo(250.0);
        assertThat(matrix.stock()).isEqualTo(1);
        assertThat(alien.stock()).isEqualTo(1);
        assertThat(carrito.estaVacio()).isTrue();
    }

    @Test
    void generarCompra_conStockInsuficienteNoDescuentaStockNiVaciaCarrito() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Carrito carrito = new Carrito(cliente);
        Pelicula pelicula = pelicula("Matrix", 100.0, 2);
        carrito.agregarPelicula(pelicula);
        carrito.agregarPelicula(pelicula);
        setField(pelicula, "stock", 1);

        assertThatThrownBy(carrito::generarCompra)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No hay stock suficiente");

        assertThat(pelicula.stock()).isEqualTo(1);
        assertThat(carrito.cantidadTotalProductos()).isEqualTo(2);
    }

    @Test
    void generarCompra_validaTodoElStockAntesDeDescontarCualquierPelicula() throws ReflectiveOperationException {
        Carrito carrito = new Carrito(new Cliente("Ana", "Pérez", "ana@example.com"));
        Pelicula matrix = pelicula("Matrix", 100.0, 1);
        Pelicula alien = pelicula("Alien", 50.0, 1);
        carrito.agregarPelicula(matrix);
        carrito.agregarPelicula(alien);
        setField(alien, "stock", 0);

        assertThatThrownBy(carrito::generarCompra)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No hay stock suficiente");

        assertThat(matrix.stock()).isEqualTo(1);
        assertThat(alien.stock()).isZero();
        assertThat(carrito.cantidadTotalProductos()).isEqualTo(2);
    }

    @Test
    void toDTO_incluyeIdentificadoresYItemsDelCarrito() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Carrito carrito = new Carrito(cliente);
        Pelicula pelicula = pelicula("Matrix", 100.0, 2);
        carrito.agregarPelicula(pelicula);
        setField(cliente, "id", 3L);
        setField(carrito, "id", 4L);

        assertThat(carrito.id()).isEqualTo("4");
        CarritoDTO dto = carrito.toDTO();

        assertThat(dto.idCarrito()).isEqualTo(4L);
        assertThat(dto.cliente().idCliente()).isEqualTo(3L);
        assertThat(dto.items()).containsExactly(
                new ItemCarritoDTO(null, pelicula.toDTO()));
    }

    private static void setItemId(ItemCarrito item, Long id) throws ReflectiveOperationException {
        setField(item, "id", id);
    }

    private static void setField(Object target, String fieldName, Object value) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
