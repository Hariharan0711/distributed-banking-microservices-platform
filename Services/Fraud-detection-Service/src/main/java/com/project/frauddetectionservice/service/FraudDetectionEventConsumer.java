package com.project.frauddetectionservice.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class FraudDetectionEventConsumer {

    private final FraudDtetectionService service;

    @KafkaListener(topics = "transaction.initiated",groupId = "fraud-detection.service")
    public void consumeTransactionInitiated(@Payload Map<String,Object> payload){
        log.info("Received transaction for fraud check {}",payload.get("transactionId"));

        try {
            service.checkTranscation(payload);
        } catch (Exception e) {
            log.error("Error in fraud detection",e);
        }
    }
}
