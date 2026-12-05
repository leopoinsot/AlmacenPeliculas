package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeliculaTest {

    @Test
    void constructorYToDTO_conservanCamposYAsociaciones() {
        var dto = pelicula(5).toDTO();

        assertThat(dto.idPelicula()).isNull();
        assertThat(dto.titulo()).isEqualTo("Matrix");
        assertThat(dto.fechaSalida()).isEqualTo(LocalDate.of(1999, 3, 31));
        assertThat(dto.formato()).isEqualTo(Formato.BlueRay);
        assertThat(dto.genero()).isEqualTo(Genero.Ciencia_Ficcion);
        assertThat(dto.sinopsis()).isEqualTo("Sinopsis");
        assertThat(dto.condicion()).isEqualTo("Nuevo");
        assertThat(dto.imagenChica()).isEqualTo("chica.jpg");
        assertThat(dto.imagenGrande()).isEqualTo("grande.jpg");
        assertThat(dto.precio()).isEqualTo(4999.99);
        assertThat(dto.stock()).isEqualTo(5);
        assertThat(dto.actores()).containsExactly(new ActorDTO(null, "Keanu Reeves"));
        assertThat(dto.directores()).containsExactly(new DirectorDTO(null, "Lana Wachowski"));
    }

    @Test
    void idDevuelveIdentificadorCuandoLaPeliculaEstaPersistida() throws ReflectiveOperationException {
        Pelicula pelicula = pelicula(1);
        Field id = Pelicula.class.getDeclaredField("idPelicula");
        id.setAccessible(true);
        id.set(pelicula, 31L);

        assertThat(pelicula.toDTO().idPelicula()).isEqualTo(31L);
    }

    @Test
    void settersActualizanCamposDeLaPelicula() {
        Pelicula pelicula = pelicula(2);
        LocalDate nuevaFecha = LocalDate.of(2000, 1, 1);

        pelicula.actualizarDatos(
                "Matrix Reloaded", nuevaFecha, List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Drama, "Nueva sinopsis", "Usado",
                "nueva-chica.jpg", "nueva-grande.jpg", 200.0, 8);

        var dto = pelicula.toDTO();
        assertThat(dto.titulo()).isEqualTo("Matrix Reloaded");
        assertThat(dto.fechaSalida()).isEqualTo(nuevaFecha);
        assertThat(dto.actores()).extracting(ActorDTO::actor).containsExactly("Actor");
        assertThat(dto.directores()).extracting(DirectorDTO::director).containsExactly("Director");
        assertThat(dto.formato()).isEqualTo(Formato.DVD);
        assertThat(dto.genero()).isEqualTo(Genero.Drama);
        assertThat(dto.sinopsis()).isEqualTo("Nueva sinopsis");
        assertThat(dto.condicion()).isEqualTo("Usado");
        assertThat(dto.imagenChica()).isEqualTo("nueva-chica.jpg");
        assertThat(dto.imagenGrande()).isEqualTo("nueva-grande.jpg");
        assertThat(dto.precio()).isEqualTo(200.0);
        assertThat(dto.stock()).isEqualTo(8);
    }

    @Test
    void tieneStockSuficiente_comparaCantidadRequerida() {
        Pelicula pelicula = pelicula(3);

        assertThat(pelicula.tieneStockSuficiente(3)).isTrue();
        assertThat(pelicula.tieneStockSuficiente(4)).isFalse();
        assertThat(pelicula.tieneStockSuficiente(0)).isFalse();
    }

    @Test
    void reducirStock_descuentaCantidadValida() {
        Pelicula pelicula = pelicula(5);

        pelicula.reducirStock(2);

        assertThat(pelicula.stock()).isEqualTo(3);
        assertThatThrownBy(() -> pelicula.reducirStock(0))
                .isInstanceOf(IllegalArgumentException.class);
        pelicula.reducirStock(3);
        assertThat(pelicula.stock()).isZero();
    }

    @Test
    void reducirStock_rechazaCantidadNegativaOStockInsuficiente() {
        Pelicula pelicula = pelicula(2);

        assertThatThrownBy(() -> pelicula.reducirStock(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad a reducir debe ser mayor a cero.");
        assertThatThrownBy(() -> pelicula.reducirStock(3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No hay suficiente stock para la película: Matrix");
        assertThat(pelicula.stock()).isEqualTo(2);
    }

    @Test
    void validaDatosObligatoriosYLimitesDeStock() {
        assertThatThrownBy(() -> new Pelicula(" ", LocalDate.now(), List.of(new Actor("A")),
                List.of(new Director("D")), Formato.DVD, Genero.Drama, "S", "N", "i", "g", 1.0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Pelicula("Film", LocalDate.now(), List.of(), List.of(new Director("D")),
                Formato.DVD, Genero.Drama, "S", "N", "i", "g", 1.0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Pelicula("Film", LocalDate.now(), List.of(new Actor("A")), List.of(),
                Formato.DVD, Genero.Drama, "S", "N", "i", "g", 1.0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pelicula(0).actualizarDatos("Film", LocalDate.now(),
                List.of(new Actor("A")), List.of(new Director("D")), Formato.DVD, Genero.Drama,
                "S", "N", "i", "g", 0.0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pelicula(0).actualizarDatos("Film", LocalDate.now(),
                List.of(new Actor("A")), List.of(new Director("D")), Formato.DVD, Genero.Drama,
                "S", "N", "i", "g", 1.0, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validaYAgregaValoracionesAlPromedio() {
        Pelicula pelicula = pelicula(1);
        assertThat(pelicula.promedioValoraciones()).isZero();
        pelicula.registrarValoracion(5);
        pelicula.registrarValoracion(3);
        assertThat(pelicula.promedioValoraciones()).isEqualTo(4.0);
        assertThat(pelicula.cantidadValoraciones()).isEqualTo(2);
        assertThatThrownBy(() -> pelicula.registrarValoracion(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(pelicula.toDTO().promedioValoraciones()).isEqualTo(4.0);
    }

    private static Pelicula pelicula(int stock) {
        return new Pelicula("Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Keanu Reeves")), List.of(new Director("Lana Wachowski")),
                Formato.BlueRay, Genero.Ciencia_Ficcion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 4999.99, stock);
    }
}
