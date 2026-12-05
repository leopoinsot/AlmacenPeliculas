package org.unrn.peliculas.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;
import org.unrn.peliculas.model.entity.Carrito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CarritoRepositoryTest {

    @Autowired
    private CarritoRepository carritoRepository;

    @Test
    void persisteElCarritoPorSubjectConProyeccionLocal() {
        Carrito carrito = new Carrito("keycloak-subject-ana");
        carrito.agregarPelicula(pelicula(12L));
        carritoRepository.saveAndFlush(carrito);

        Carrito cargado = carritoRepository.findByOwnerSubject("keycloak-subject-ana").orElseThrow();

        assertThat(cargado.ownerSubject()).isEqualTo("keycloak-subject-ana");
        assertThat(cargado.items()).singleElement().satisfies(item -> {
            assertThat(item.peliculaId()).isEqualTo(12L);
            assertThat(item.toDTO(null).pelicula().titulo()).isEqualTo("Matrix");
        });
    }

    @Test
    void cadaSubjectTieneSuPropioCarrito() {
        carritoRepository.saveAndFlush(new Carrito("subject-ana"));
        carritoRepository.saveAndFlush(new Carrito("subject-bruno"));

        assertThat(carritoRepository.findByOwnerSubject("subject-ana")).isPresent();
        assertThat(carritoRepository.findByOwnerSubject("subject-bruno")).isPresent();
    }

    private static PeliculaCatalogoDTO pelicula(Long id) {
        return new PeliculaCatalogoDTO(id, "Matrix", null, List.of(), List.of(),
                "DVD", "Accion", "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 100.0, 100.0, 5);
    }
}
