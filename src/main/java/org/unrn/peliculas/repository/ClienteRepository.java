package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
}