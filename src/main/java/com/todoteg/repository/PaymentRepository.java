package com.todoteg.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.todoteg.model.Payment;
import com.todoteg.model.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByProviderOrderId(String providerOrderId);

    Optional<Payment> findByOrder_Id(Long orderId);

    /** Checkouts en vuelo (CREATED) de una cuenta, para cancelarlos al iniciar uno nuevo. */
    List<Payment> findByOrder_Account_IdAndStatus(Long accountId, PaymentStatus status);
}
