package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.Actor;

import java.util.Optional;

public interface ActorRepository extends JpaRepository<Actor, Long> {
    Optional<Actor> findByActor(String actor);
}
