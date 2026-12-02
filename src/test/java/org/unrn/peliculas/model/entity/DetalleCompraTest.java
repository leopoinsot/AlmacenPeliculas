package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.DetalleCompraDTO;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DetalleCompraTest {

    @Test
    void subtotal_multiplicaPrecioUnitarioPorCantidad() {
        DetalleCompra detalle = new DetalleCompra(
                new Compra(new Cliente("Ana", "Pérez", "ana@example.com")),
                pelicula(), 3, 40.0);

        assertThat(detalle.subtotal()).isEqualTo(120.0);
        assertThat(detalle.cantidad()).isEqualTo(3);
        assertThat(detalle.precioUnitario()).isEqualTo(40.0);
    }

    @Test
    void toDTO_incluyePeliculaCantidadYPrecio() {
        Pelicula pelicula = pelicula();
        DetalleCompra detalle = new DetalleCompra(
                new Compra(new Cliente("Ana", "Pérez", "ana@example.com")),
                pelicula, 2, 75.0);

        DetalleCompraDTO dto = detalle.toDTO();

        assertThat(dto.idDetalleCompra()).isNull();
        assertThat(dto.pelicula().titulo()).isEqualTo("Matrix");
        assertThat(dto.cantidad()).isEqualTo(2);
        assertThat(dto.precioUnitario()).isEqualTo(75.0);
    }

    @Test
    void idYToDTO_incluyenIdCuandoElDetalleEstaPersistido() throws ReflectiveOperationException {
        DetalleCompra detalle = new DetalleCompra(
                new Compra(new Cliente("Ana", "Pérez", "ana@example.com")),
                pelicula(), 2, 75.0);
        Field id = DetalleCompra.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(detalle, 13L);

        assertThat(detalle.toDTO().idDetalleCompra()).isEqualTo(13L);
    }

    @Test
    void toDTO_admiteDetalleSinPelicula() {
        DetalleCompra detalle = new DetalleCompra(
                new Compra(new Cliente("Ana", "Pérez", "ana@example.com")),
                null, 1, 10.0);

        assertThat(detalle.toDTO().pelicula()).isNull();
        assertThat(detalle.subtotal()).isEqualTo(10.0);
    }

    private static Pelicula pelicula() {
        return new Pelicula("Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 75.0, 3);
    }
}
