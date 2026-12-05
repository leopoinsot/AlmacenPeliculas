package org.unrn.peliculas.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.unrn.peliculas.model.entity.Pelicula;

import java.util.Collection;
import java.util.List;

public interface PeliculaRepository extends JpaRepository<Pelicula, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pelicula p where p.idPelicula in :peliculaIds order by p.idPelicula")
    List<Pelicula> findAllByIdForUpdate(@Param("peliculaIds") Collection<Long> peliculaIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pelicula p where p.idPelicula = :peliculaId")
    java.util.Optional<Pelicula> findByIdForRating(@Param("peliculaId") Long peliculaId);
}
