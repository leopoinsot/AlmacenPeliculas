package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.Rating;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    boolean existsByKeycloakSubjectAndPeliculaId(String keycloakSubject, Long peliculaId);

    List<Rating> findAllByPeliculaIdOrderByCreatedAtDesc(Long peliculaId);

    Optional<Rating> findByIdAndKeycloakSubject(Long id, String keycloakSubject);
}
