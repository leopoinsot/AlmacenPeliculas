package org.unrn.peliculas.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.unrn.peliculas.model.PurchaseDocument;

import java.util.List;
import java.util.Optional;

public interface PurchaseRepository extends MongoRepository<PurchaseDocument, String> {
    Optional<PurchaseDocument> findByCheckoutId(String checkoutId);
    Optional<PurchaseDocument> findByIdAndSubject(String id, String subject);
    List<PurchaseDocument> findAllBySubjectAndStateOrderByFechaDesc(
            String subject, org.unrn.peliculas.model.CheckoutState state);
}
