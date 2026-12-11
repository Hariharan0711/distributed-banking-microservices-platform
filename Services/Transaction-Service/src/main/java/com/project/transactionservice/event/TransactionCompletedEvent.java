package com.project.transactionservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionCompletedEvent {


        private String transactionId;

        private String senderAccountNumber;

        private String receiverAccountNumber;

        private BigDecimal amount;

        private String description;


}
