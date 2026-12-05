package org.unrn.peliculas.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class PeliculaRepositoryTest {

    @Autowired
    private PeliculaRepository peliculaRepository;

    @Test
    void saveAndFlush_aceptaSinopsisLargaEImagenesMayoresAUnMegabyte() {
        String sinopsis = "s".repeat(1000);
        String imagen = "data:image/png;base64," + "A".repeat(1_100_000);
        Pelicula pelicula = new Pelicula(
                "Película con sinopsis extensa",
                LocalDate.of(2025, 1, 1),
                List.of(new Actor("Actor de prueba")),
                List.of(new Director("Director de prueba")),
                Formato.DVD,
                Genero.Drama,
                sinopsis,
                "Nuevo",
                imagen,
                imagen,
                1000.0,
                1
        );

        Pelicula guardada = peliculaRepository.saveAndFlush(pelicula);

        assertThat(peliculaRepository.findById(guardada.toDTO().idPelicula()))
                .isPresent()
                .get()
                .extracting(Pelicula::toDTO)
                .satisfies(dto -> {
                    assertThat(dto.sinopsis()).isEqualTo(sinopsis);
                    assertThat(dto.imagenChica()).hasSize(imagen.length());
                    assertThat(dto.imagenGrande()).hasSize(imagen.length());
                });
    }
}
