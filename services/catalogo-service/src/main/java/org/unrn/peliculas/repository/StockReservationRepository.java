package org.unrn.peliculas.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.unrn.peliculas.model.entity.StockReservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface StockReservationRepository extends JpaRepository<StockReservation, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StockReservation r where r.checkoutId = :checkoutId")
    Optional<StockReservation> findLockedByCheckoutId(@Param("checkoutId") String checkoutId);

    @Query("select r.checkoutId from StockReservation r where r.status = 'ACTIVE' and r.expiresAt <= :now")
    List<String> findExpiredCheckoutIds(@Param("now") Instant now);
}
