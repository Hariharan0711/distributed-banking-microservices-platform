package com.project.transactionservice.Repository;

import com.project.transactionservice.model.Transaction;
import com.project.transactionservice.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactioRepo extends JpaRepository<Transaction,String> {

    List<Transaction> findBySenderAccountNumberOrReceiverAccountNumberOrderByCreatedAtDesc(
            String sender, String receiver);

    List<Transaction> findByStatusAndCreatedAtBefore(
            TransactionStatus status,
            LocalDateTime cutoffTime
    );

    @Modifying
    @Transactional
    @Query("update Transaction t set t.status = :to where t.id = :id and t.status = :from")
    int claim(@Param("id") String id,
              @Param("from") TransactionStatus from,
              @Param("to") TransactionStatus to);

}

