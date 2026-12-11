package com.project.paymentservice.service;

import com.project.paymentservice.Repository.PaymentRepo;
import com.project.paymentservice.client.AccountServiceClient;
import com.project.paymentservice.client.PaymentGatewayClient;
import com.project.paymentservice.dto.CreatePaymentRequest;
import com.project.paymentservice.dto.PaymentOrderResponse;
import com.project.paymentservice.model.Payment;
import com.project.paymentservice.model.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepo repo;
    private final AccountServiceClient accountServiceClient;
    private final PaymentGatewayClient paymentGatewayClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String PAYMENT_COMPLETED_TOPIC = "payment.completed";
    private static final String PAYMENT_FAILED_TOPIC = "payment.failed";

    public PaymentOrderResponse createPayment(CreatePaymentRequest request) {
        log.info("Creating payment for account: {} amount: {}", request.getAccountNumber(), request.getAmount()); //[cite: 26]

        Payment payment = Payment.builder()
                .accountNumber(request.getAccountNumber())
                .amount(request.getAmount())
                .currency("USD")
                .status(PaymentStatus.PENDING)
                .description(request.getDescription())
                .build();
        Payment saved = repo.save(payment);

        try {
            accountServiceClient.deductBalance(request.getAccountNumber(), request.getAmount());
        } catch (Exception e) {
            log.error("Failed to deduct balance for payment {}: {}", saved.getId(), e.getMessage());
            handlePaymentFailure(saved, "Account deduction failed: " + e.getMessage(), false);
            return toResponse(saved);
        }

        Map<String, Object> gatewayRequest = new HashMap<>();
        gatewayRequest.put("paymentId", saved.getId());
        gatewayRequest.put("amount", request.getAmount());
        gatewayRequest.put("accountNumber", request.getAccountNumber());

        try {
            Map<String, Object> gatewayResponse = paymentGatewayClient.processMockPayment(gatewayRequest);
            String gatewayPaymentId = (String) gatewayResponse.get("Payment_ID");
            String status = (String) gatewayResponse.get("status");

            if ("SUCCESS".equalsIgnoreCase(status)) {
                handlePaymentSuccess(saved, gatewayPaymentId);
            } else {
                String gatewayMsg = gatewayResponse.get("message") != null
                        ? gatewayResponse.get("message").toString()
                        : "Declined by payment gateway";
                handlePaymentFailure(saved, gatewayMsg, true);
            }
        } catch (Exception e) {
            log.error("Error communicating with Payment Gateway for payment {}", saved.getId(), e); //[cite: 26]
            handlePaymentFailure(saved, "Gateway error: " + e.getMessage(), true);
        }

        return toResponse(saved);
    }

    private void handlePaymentSuccess(Payment payment, String gatewayPaymentId) {
        payment.setGatewayPaymentId(gatewayPaymentId);
        payment.setStatus(PaymentStatus.COMPLETED);
        repo.save(payment);

        Map<String, Object> event = new HashMap<>();
        event.put("paymentId", payment.getId());
        event.put("amount", payment.getAmount());
        event.put("accountNumber", payment.getAccountNumber());
        event.put("gatewayPaymentId", gatewayPaymentId);

        kafkaTemplate.send(PAYMENT_COMPLETED_TOPIC, payment.getId(), event);
        log.info("Payment completed and event published: {}", gatewayPaymentId);
    }

    private void handlePaymentFailure(Payment payment, String reason, boolean refundRequired) {
        if (refundRequired) {
            try {
                accountServiceClient.creditBalance(payment.getAccountNumber(), payment.getAmount());
                log.info("Refunded {} to account {} after failed payment {}",
                        payment.getAmount(), payment.getAccountNumber(), payment.getId()); //[cite: 1, 26]
            } catch (Exception refundEx) {
                log.error("CRITICAL: Refund failed for payment {} on account {}: {}",
                        payment.getId(), payment.getAccountNumber(), refundEx.getMessage()); //[cite: 1, 26]
                reason = reason + " (Refund failed: " + refundEx.getMessage() + ")";
            }
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason(reason);
        repo.save(payment); //[cite: 26]

        Map<String, Object> event = new HashMap<>();
        event.put("paymentId", payment.getId());
        event.put("amount", payment.getAmount());
        event.put("accountNumber", payment.getAccountNumber());
        event.put("reason", reason); //[cite: 26]

        kafkaTemplate.send(PAYMENT_FAILED_TOPIC, payment.getId(), event);
        log.warn("Payment failed and event published: {}", reason); //[cite: 26]
    }

    private PaymentOrderResponse toResponse(Payment payment) {
        return PaymentOrderResponse.builder()
                .paymentId(payment.getId())
                .gatewayPaymentId(payment.getGatewayPaymentId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .build(); //[cite: 22, 26]
    }

    public void handlewebhook(Map<String, Object> payload) {
        log.info("Received webhook payload: {}", payload);
    }
}