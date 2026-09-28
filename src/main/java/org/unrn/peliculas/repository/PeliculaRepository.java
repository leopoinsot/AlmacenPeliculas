package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.Pelicula;

public interface PeliculaRepository extends JpaRepository<Pelicula, Long> {
}
