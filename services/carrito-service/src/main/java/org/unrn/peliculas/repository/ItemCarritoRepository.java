package org.unrn.peliculas.repository;

import org.unrn.peliculas.model.entity.ItemCarrito;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemCarritoRepository extends JpaRepository<ItemCarrito, Long> {
}