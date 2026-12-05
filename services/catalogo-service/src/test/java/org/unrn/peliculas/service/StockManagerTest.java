package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.PeliculaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(StockManager.class)
class StockManagerTest {

    @Autowired
    private StockManager stockManager;
    @Autowired
    private PeliculaRepository peliculaRepository;
    @MockitoBean
    private CatalogoEventService catalogoEventService;

    @Test
    void descontar_aplicaTodasLasCantidadesEnUnaTransaccion() {
        Pelicula matrix = peliculaRepository.saveAndFlush(pelicula("Matrix", 4));
        Pelicula alien = peliculaRepository.saveAndFlush(pelicula("Alien", 3));

        stockManager.descontar(Map.of(matrix.toDTO().idPelicula(), 2, alien.toDTO().idPelicula(), 1));

        assertThat(peliculaRepository.findById(matrix.toDTO().idPelicula()).orElseThrow().stock()).isEqualTo(2);
        assertThat(peliculaRepository.findById(alien.toDTO().idPelicula()).orElseThrow().stock()).isEqualTo(2);
    }

    @Test
    void descontar_siUnProductoNoTieneStockNoDescuentaNinguno() {
        Pelicula matrix = peliculaRepository.saveAndFlush(pelicula("Matrix", 4));
        Pelicula alien = peliculaRepository.saveAndFlush(pelicula("Alien", 1));

        assertThatThrownBy(() ->
                stockManager.descontar(Map.of(matrix.toDTO().idPelicula(), 2, alien.toDTO().idPelicula(), 2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No hay suficiente stock");

        assertThat(peliculaRepository.findById(matrix.toDTO().idPelicula()).orElseThrow().stock()).isEqualTo(4);
        assertThat(peliculaRepository.findById(alien.toDTO().idPelicula()).orElseThrow().stock()).isEqualTo(1);
    }

    @Test
    void descontarValidaEntradaYExistenciaDeTodasLasPeliculas() {
        assertThatThrownBy(() -> stockManager.descontar(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> stockManager.descontar(Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> stockManager.descontar(Map.of(1L, 0)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> stockManager.descontar(Map.of(999L, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No existe película");
    }

    private static Pelicula pelicula(String titulo, int stock) {
        return new Pelicula(titulo, LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor " + titulo)), List.of(new Director("Director " + titulo)),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 100.0, stock);
    }
}
