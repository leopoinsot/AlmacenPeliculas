package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.ProcessedRatingEvent;

public interface ProcessedRatingEventRepository extends JpaRepository<ProcessedRatingEvent, String> {

    boolean existsByRatingId(String ratingId);
}
