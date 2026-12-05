package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.unrn.peliculas.model.entity.ProcessedCatalogEvent;

public interface ProcessedCatalogEventRepository extends JpaRepository<ProcessedCatalogEvent, String> {
}
