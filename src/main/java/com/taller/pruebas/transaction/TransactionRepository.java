package com.taller.pruebas.transaction;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Devuelve las transacciones con {@code createdAt} dentro del rango
     * [start, end], ambos extremos inclusive (SQL BETWEEN), ordenadas por fecha.
     */
    List<Transaction> findByCreatedAtBetweenOrderByCreatedAtAsc(LocalDateTime start, LocalDateTime end);
}
