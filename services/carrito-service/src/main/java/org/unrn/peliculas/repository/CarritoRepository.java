package org.unrn.peliculas.repository;

import org.unrn.peliculas.model.entity.Carrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface CarritoRepository extends JpaRepository<Carrito, Long> {
    Optional<Carrito> findByOwnerSubject(String ownerSubject);

    @Query("select distinct c from Carrito c join fetch c.items i where i.peliculaId = :peliculaId")
    List<Carrito> findAllContainingPelicula(@Param("peliculaId") Long peliculaId);
}