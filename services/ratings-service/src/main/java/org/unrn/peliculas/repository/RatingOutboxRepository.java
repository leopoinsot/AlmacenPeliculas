package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.RatingOutboxEvent;

import java.util.List;

public interface RatingOutboxRepository extends JpaRepository<RatingOutboxEvent, String> {

    List<RatingOutboxEvent> findTop20ByPublishedAtIsNullOrderByCreatedAtAsc();
}
