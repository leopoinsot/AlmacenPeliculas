package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.CompraDTO;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CompraTest {

    @Test
    void compraNuevaInicializaFechaTotalYDescuento() {
        Compra compra = new Compra(new Cliente("Ana", "Pérez", "ana@example.com"));

        assertThat(compra.toDTO().idCompra()).isNull();
        assertThat(compra.fecha()).isNotNull();
        assertThat(compra.total()).isZero();
        assertThat(compra.descuentoAplicado()).isZero();
        assertThat(compra.detalles()).isEmpty();
    }

    @Test
    void agregarDetalle_actualizaTotalYDTO() {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Compra compra = new Compra(cliente);
        Pelicula pelicula = pelicula();

        compra.agregarDetalle(new DetalleCompra(compra, pelicula, 2, 50.0));
        compra.agregarDetalle(new DetalleCompra(compra, pelicula, 1, 25.0));

        assertThat(compra.total()).isEqualTo(125.0);
        assertThat(compra.detalles()).hasSize(2);
        CompraDTO dto = compra.toDTO();
        assertThat(dto.total()).isEqualTo(125.0);
        assertThat(dto.detalles()).hasSize(2);
        assertThat(dto.cliente().idCliente()).isNull();
    }

    @Test
    void idYToDTO_incluyenIdentificadoresCuandoLaCompraEstaPersistida() throws ReflectiveOperationException {
        Cliente cliente = new Cliente("Ana", "Pérez", "ana@example.com");
        Compra compra = new Compra(cliente);
        setField(cliente, "id", 7L);
        setField(compra, "id", 11L);

        assertThat(compra.toDTO().idCompra()).isEqualTo(11L);
        assertThat(compra.toDTO().cliente().idCliente()).isEqualTo(7L);
    }

    private static Pelicula pelicula() {
        return new Pelicula("Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 50.0, 3);
    }

    private static void setField(Object target, String fieldName, Object value) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
