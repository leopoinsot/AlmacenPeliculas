package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.CarritoDTO;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClienteTest {

    @Test
    void clienteNuevoTieneCarritoVacioYTotalCero() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");

        assertThat(cliente.id()).isNull();
        assertThat(cliente.cantidadProductosEnCarrito()).isZero();
        assertThat(cliente.sumaTotalCarrito()).isZero();
        assertThat(cliente.carrito().cliente().idCliente()).isNull();
        assertThat(cliente.carrito().items()).isEmpty();
    }

    @Test
    void agregarAlCarrito_actualizaCantidadTotalYDTO() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Pelicula pelicula = pelicula("Matrix", 125.0, 2);

        cliente.agregarAlCarrito(pelicula);

        assertThat(cliente.cantidadProductosEnCarrito()).isEqualTo(1);
        assertThat(cliente.sumaTotalCarrito()).isEqualTo(125.0);
        assertThat(cliente.carrito().items()).hasSize(1);
    }

    @Test
    void agregarAlCarrito_inicializaElCarritoSiNoExiste() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Field carritoField = Cliente.class.getDeclaredField("carrito");
        carritoField.setAccessible(true);
        carritoField.set(cliente, null);

        cliente.agregarAlCarrito(pelicula("Matrix", 125.0, 1));

        assertThat(cliente.cantidadProductosEnCarrito()).isEqualTo(1);
        assertThat(cliente.sumaTotalCarrito()).isEqualTo(125.0);
    }

    @Test
    void quitarProductoDelCarrito_eliminaElItem() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        cliente.agregarAlCarrito(pelicula("Matrix", 125.0, 2));
        setItemId(cliente, 12L);

        cliente.quitarProductoDelCarrito(12L);

        assertThat(cliente.cantidadProductosEnCarrito()).isZero();
        assertThat(cliente.sumaTotalCarrito()).isZero();
    }

    @Test
    void quitarProductoDelCarrito_itemInexistentePropagaExcepcion() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");

        assertThatThrownBy(() -> cliente.quitarProductoDelCarrito(99L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void confirmarCompra_devuelveCompraYVaciaCarrito() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Pelicula pelicula = pelicula("Matrix", 125.0, 2);
        cliente.agregarAlCarrito(pelicula);

        Compra compra = cliente.confirmarCompra();

        assertThat(compra.total()).isEqualTo(125.0);
        assertThat(compra.detalles()).hasSize(1);
        assertThat(pelicula.stock()).isEqualTo(1);
        assertThat(cliente.cantidadProductosEnCarrito()).isZero();
    }

    @Test
    void confirmarCompra_agregaCompraAlHistorialDelCliente() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        cliente.agregarAlCarrito(pelicula("Matrix", 125.0, 1));

        Compra compra = cliente.confirmarCompra();

        Field comprasField = Cliente.class.getDeclaredField("compras");
        comprasField.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Compra> compras = (List<Compra>) comprasField.get(cliente);

        assertThat(compras).containsExactly(compra);
    }

    @Test
    void confirmarCompra_conCarritoVacioPropagaExcepcion() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");

        assertThatThrownBy(cliente::confirmarCompra)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("El carrito está vacío.");
    }

    @Test
    void metodosDeCarritoDevuelvenValoresVaciosSiNoHayCarrito() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Field carritoField = Cliente.class.getDeclaredField("carrito");
        carritoField.setAccessible(true);
        carritoField.set(cliente, null);

        cliente.quitarProductoDelCarrito(1L);

        assertThat(cliente.cantidadProductosEnCarrito()).isZero();
        assertThat(cliente.sumaTotalCarrito()).isZero();
    }

    @Test
    void idDevuelveIdentificadorComoTextoCuandoElClienteEstaPersistido() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Field id = Cliente.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(cliente, 21L);

        assertThat(cliente.id()).isEqualTo(21L);
        assertThat(cliente.carrito().cliente().idCliente()).isEqualTo(21L);
    }

    private static Pelicula pelicula(String titulo, double precio, int stock) {
        return new Pelicula(titulo, LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", precio, stock);
    }

    private static void setItemId(Cliente cliente, Long id) throws ReflectiveOperationException {
        Field carritoField = Cliente.class.getDeclaredField("carrito");
        carritoField.setAccessible(true);
        Carrito carrito = (Carrito) carritoField.get(cliente);
        ItemCarrito item = carrito.items().get(0);
        Field field = ItemCarrito.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(item, id);
    }
}
