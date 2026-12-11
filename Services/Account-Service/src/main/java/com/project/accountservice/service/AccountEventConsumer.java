package com.project.accountservice.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountEventConsumer {

    private final AccountService service;
    private final StringRedisTemplate stringRedisTemplate;

    @KafkaListener(topics = "transaction.completed")
    public void consumerTranscationCompleted(@Payload Map<String,Object> payload){

        try {
            String receiverAccountNumber = (String) payload.get("receiverAccountNumber");
            BigDecimal amount = new BigDecimal( payload.get("amount").toString());
            log.info("Crediting account: {} amount: {}", receiverAccountNumber,amount);
            service.creditBalance(receiverAccountNumber,amount);
        } catch (Exception e) {
            log.error("Error in crediting amount" + e.getMessage());
        }

    }


    @KafkaListener(topics = "fraud.detected")
    public void consumeFraudDetected(@Payload Map<String,Object> payload){

        try {
            String accountNumber = (String) payload.get("accountNumber");

            log.info("Fraud Detected Blocking Account: {}", accountNumber);
            service.blockAccount(accountNumber);
        } catch (Exception e) {
            log.error("Error in Blocking Account" + e.getMessage());
        }
    }


    @KafkaListener(topics = "refund.requested", groupId = "account-service-group")
    public void handleRefundRequested(Map<String, Object> payload) {
        String transactionId = String.valueOf(payload.get("transactionId"));
        String senderAccountNumber = String.valueOf(payload.get("senderAccountNumber"));
        BigDecimal amount = new BigDecimal(payload.get("amount").toString());

        String refundKey = "refund:done:" + transactionId;
        Boolean firstTime = stringRedisTemplate.opsForValue()
                .setIfAbsent(refundKey, "1", Duration.ofDays(7));

        if (Boolean.FALSE.equals(firstTime)) {
            log.info("Duplicate refund event ignored for transaction {}", transactionId);
            return;
        }

        try {
            log.info("Received refund event for txn {} -> credit {} to account {}",
                    transactionId, amount, senderAccountNumber);
            service.creditBalance(senderAccountNumber, amount);
        } catch (Exception e) {
            stringRedisTemplate.delete(refundKey);
            log.error("Refund failed for transaction {}", transactionId, e);
            throw e;
        }
    }
}
