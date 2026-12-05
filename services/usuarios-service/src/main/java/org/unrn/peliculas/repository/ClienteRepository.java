package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.Cliente;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByKeycloakSubject(String keycloakSubject);

    Optional<Cliente> findFirstByEmailAndKeycloakSubjectIsNullOrderByIdAsc(String email);
}
