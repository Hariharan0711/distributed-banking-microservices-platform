package com.project.transactionservice.service;


import com.project.transactionservice.Repository.TransactioRepo;
import com.project.transactionservice.model.Transaction;
import com.project.transactionservice.model.TransactionStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class TransactionEventConsumer {

    private final TransactioRepo repo;
    private final RedisTemplate<String,String> redisTemplate;
    private final KafkaTemplate<String,Object> kafkaTemplate;
    private static final long OTP_EXP_TIME = 5;
    private final TransactionService service;
    private static final String TRANSACTION_OTP_GENERATED_TOPIC = "transaction.otp.generated";
    private static final SecureRandom RANDOM = new SecureRandom();


    @KafkaListener(topics = "verification.required")
    public void consumeVerificationRequired(@Payload Map<String,Object> payload){

        try {
            String transactionId = (String) payload.get("transactionId");
            String accountNumber = (String) payload.get("accountNumber");
            String reason = (String) payload.get("reason");

            log.info("Verification required Transaction:{} reason:{}",
                    transactionId,reason);

            Transaction transaction = repo.findById(transactionId)
                    .orElseThrow(() -> new RuntimeException("Transaction not found"+ transactionId));

            if(transaction.getStatus() != TransactionStatus.PROCESSING){
                log.warn("Transaction:{} not processing",transactionId);
                return;
            }

            String otp = String.format("%06d", RANDOM.nextInt(1_000_000));
            String otpKey = "verification:otp:" + transactionId;
            redisTemplate.opsForValue().set(otpKey,otp,OTP_EXP_TIME, TimeUnit.MINUTES);

            log.info("OTP generated for transaction:{} expires in min:{}",
                    transactionId,OTP_EXP_TIME);

            transaction.setStatus(TransactionStatus.PENDING_VERIFICATION);
            repo.save(transaction);

            Map<String,Object> otpEvent = new HashMap<>();
            otpEvent.put("transactionId",transactionId);
            otpEvent.put("accountNumber",accountNumber);
            otpEvent.put("reason",reason);
            otpEvent.put("otp",otp);
            otpEvent.put("amount",payload.get("amount"));

            kafkaTemplate.send(TRANSACTION_OTP_GENERATED_TOPIC,transactionId,otpEvent);


        } catch (Exception e) {
            log.error("Error in Otp generation");
        }

    }

    @KafkaListener(topics = "fraud.check.clean")
    public void consumeFraudCheckCleanResult(@Payload Map<String, Object> payload) {
        try {
            String transactionId = String.valueOf(payload.get("transactionId"));
            service.processCleanResult(transactionId);
        } catch (Exception e) {
            log.error("Error processing fraud check clean result for payload: {}", payload, e);
            throw e;
        }
    }
}
