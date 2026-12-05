package org.unrn.peliculas.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.unrn.peliculas.model.PurchaseOutboxEvent;

import java.util.List;

public interface PurchaseOutboxRepository extends MongoRepository<PurchaseOutboxEvent, String> {
    List<PurchaseOutboxEvent> findTop20ByPublishedAtIsNullOrderByCreatedAtAsc();
}
