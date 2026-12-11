package com.project.transactionservice.service;


import com.project.transactionservice.dto.TransactionResponse;
import com.project.transactionservice.model.Transaction;
import org.springframework.stereotype.Service;

@Service
public class TransactionMapper {

   public TransactionResponse entityToResponse(Transaction transaction){
      return TransactionResponse.builder()
              .id(transaction.getId()).
              senderAccountNumber(transaction.getSenderAccountNumber())
              .receiverAccountNumber(transaction.getReceiverAccountNumber())
              .amount(transaction.getAmount()).
              type(transaction.getType())
              .status(transaction.getStatus())
              .description(transaction.getDescription()).
              failureReason(transaction.getFailureReason()).
              referenceNumber(transaction.getReferenceNumber()).
              createdAt(transaction.getCreatedAt()).
              completedAt(transaction.getCompletedAt()).build();
   }
}
