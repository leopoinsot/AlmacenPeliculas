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
        Pelicula pelicula = new Pelicula(
                "Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Keanu Reeves")),
                List.of(new Director("Lana Wachowski")),
                Formato.BlueRay, Genero.Ciencia_Ficcion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 4999.99, 5);

        assertThat(pelicula.getId()).isNull();
        assertThat(pelicula.getTitulo()).isEqualTo("Matrix");
        assertThat(pelicula.getFechaSalida()).isEqualTo(LocalDate.of(1999, 3, 31));
        assertThat(pelicula.getFormato()).isEqualTo(Formato.BlueRay);
        assertThat(pelicula.getGenero()).isEqualTo(Genero.Ciencia_Ficcion);
        assertThat(pelicula.getSinopsis()).isEqualTo("Sinopsis");
        assertThat(pelicula.getCondicion()).isEqualTo("Nuevo");
        assertThat(pelicula.getImagenChica()).isEqualTo("chica.jpg");
        assertThat(pelicula.getImagenGrande()).isEqualTo("grande.jpg");
        assertThat(pelicula.precio()).isEqualTo(4999.99);
        assertThat(pelicula.getStock()).isEqualTo(5);
        assertThat(pelicula.toDTO().actores()).containsExactly(new ActorDTO(null, "Keanu Reeves"));
        assertThat(pelicula.toDTO().directores()).containsExactly(new DirectorDTO(null, "Lana Wachowski"));
    }

    @Test
    void idDevuelveIdentificadorCuandoLaPeliculaEstaPersistida() throws ReflectiveOperationException {
        Pelicula pelicula = pelicula(1);
        Field id = Pelicula.class.getDeclaredField("idPelicula");
        id.setAccessible(true);
        id.set(pelicula, 31L);

        assertThat(pelicula.getId()).isEqualTo(31L);
        assertThat(pelicula.toDTO().idPelicula()).isEqualTo(31L);
    }

    @Test
    void settersActualizanCamposDeLaPelicula() {
        Pelicula pelicula = pelicula(2);
        LocalDate nuevaFecha = LocalDate.of(2000, 1, 1);

        pelicula.setTitulo("Matrix Reloaded");
        pelicula.setFechaSalida(nuevaFecha);
        pelicula.setActores(List.of(new Actor("Actor")));
        pelicula.setDirectores(List.of(new Director("Director")));
        pelicula.setFormato(Formato.DVD);
        pelicula.setGenero(Genero.Drama);
        pelicula.setSinopsis("Nueva sinopsis");
        pelicula.setCondicion("Usado");
        pelicula.setImagenChica("nueva-chica.jpg");
        pelicula.setImagenGrande("nueva-grande.jpg");
        pelicula.setPrecio(200.0);
        pelicula.setStock(8);

        assertThat(pelicula.getTitulo()).isEqualTo("Matrix Reloaded");
        assertThat(pelicula.getFechaSalida()).isEqualTo(nuevaFecha);
        assertThat(pelicula.getActores()).extracting(Actor::getActor).containsExactly("Actor");
        assertThat(pelicula.getDirectores()).extracting(Director::getDirector).containsExactly("Director");
        assertThat(pelicula.getFormato()).isEqualTo(Formato.DVD);
        assertThat(pelicula.getGenero()).isEqualTo(Genero.Drama);
        assertThat(pelicula.getSinopsis()).isEqualTo("Nueva sinopsis");
        assertThat(pelicula.getCondicion()).isEqualTo("Usado");
        assertThat(pelicula.getImagenChica()).isEqualTo("nueva-chica.jpg");
        assertThat(pelicula.getImagenGrande()).isEqualTo("nueva-grande.jpg");
        assertThat(pelicula.getPrecio()).isEqualTo(200.0);
        assertThat(pelicula.getStock()).isEqualTo(8);
    }

    @Test
    void toDTO_retornaListasVaciasCuandoAsociacionesSonNulas() {
        Pelicula pelicula = pelicula(1);
        pelicula.setActores(null);
        pelicula.setDirectores(null);

        assertThat(pelicula.toDTO().actores()).isEmpty();
        assertThat(pelicula.toDTO().directores()).isEmpty();
    }

    @Test
    void tieneStockSuficiente_comparaCantidadRequerida() {
        Pelicula pelicula = pelicula(3);

        assertThat(pelicula.tieneStockSuficiente(3)).isTrue();
        assertThat(pelicula.tieneStockSuficiente(4)).isFalse();
        assertThat(pelicula.tieneStockSuficiente(0)).isTrue();
    }

    @Test
    void reducirStock_descuentaCantidadValida() {
        Pelicula pelicula = pelicula(5);

        pelicula.reducirStock(2);

        assertThat(pelicula.getStock()).isEqualTo(3);
        pelicula.reducirStock(0);
        assertThat(pelicula.getStock()).isEqualTo(3);
        pelicula.reducirStock(3);
        assertThat(pelicula.getStock()).isZero();
    }

    @Test
    void reducirStock_rechazaCantidadNegativaOStockInsuficiente() {
        Pelicula pelicula = pelicula(2);

        assertThatThrownBy(() -> pelicula.reducirStock(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad a reducir no puede ser negativa.");
        assertThatThrownBy(() -> pelicula.reducirStock(3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No hay suficiente stock para reducir esa cantidad.");
        assertThat(pelicula.getStock()).isEqualTo(2);
    }

    private static Pelicula pelicula(int stock) {
        return new Pelicula("Matrix", LocalDate.of(1999, 3, 31), List.of(), List.of(),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 100.0, stock);
    }
}
