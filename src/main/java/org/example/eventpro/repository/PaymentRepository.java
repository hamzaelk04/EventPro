package org.example.eventpro.repository;

import org.example.eventpro.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByIdAndReservationId(Long id, Long reservationId);

    List<Payment> findByReservationIdOrderByIdDesc(Long reservationId);
}
