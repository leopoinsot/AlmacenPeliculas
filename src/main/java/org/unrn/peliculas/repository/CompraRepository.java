package org.unrn.peliculas.repository;

import org.unrn.peliculas.model.entity.Compra;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompraRepository extends JpaRepository<Compra, Long> {
}