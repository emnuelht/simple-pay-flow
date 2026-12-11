package com.api.SimplePayFlow.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.api.SimplePayFlow.Entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Payment> findByTxid(String txid);
}
