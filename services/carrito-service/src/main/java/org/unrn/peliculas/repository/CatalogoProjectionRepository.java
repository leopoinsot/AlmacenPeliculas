package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.CatalogoProjection;

public interface CatalogoProjectionRepository extends JpaRepository<CatalogoProjection, Long> {
}
