package org.unrn.peliculas.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.unrn.peliculas.model.CheckoutAttempt;

import java.util.List;
import java.util.Optional;

public interface CheckoutAttemptRepository extends MongoRepository<CheckoutAttempt, String> {
    Optional<CheckoutAttempt> findBySubjectAndIdempotencyKey(String subject, String idempotencyKey);
    List<CheckoutAttempt> findAllByStateInOrderByCreatedAtAsc(
            List<org.unrn.peliculas.model.CheckoutState> states);
}
