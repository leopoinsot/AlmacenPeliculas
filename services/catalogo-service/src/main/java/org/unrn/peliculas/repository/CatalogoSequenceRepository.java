package org.unrn.peliculas.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.unrn.peliculas.model.entity.CatalogoSequence;

import java.util.Optional;

public interface CatalogoSequenceRepository extends JpaRepository<CatalogoSequence, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CatalogoSequence s where s.peliculaId = :peliculaId")
    Optional<CatalogoSequence> findLockedByPeliculaId(@Param("peliculaId") Long peliculaId);
}
