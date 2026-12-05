package org.unrn.peliculas.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.unrn.peliculas.model.entity.CatalogoOutboxEvent;

import java.util.Optional;

public interface CatalogoOutboxRepository extends JpaRepository<CatalogoOutboxEvent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CatalogoOutboxEvent> findFirstByPublishedAtIsNullOrderByIdAsc();
}
