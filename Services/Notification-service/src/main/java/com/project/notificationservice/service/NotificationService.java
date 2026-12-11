package com.project.notificationservice.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class NotificationService {



    @KafkaListener(topics ="transaction.otp.generated")
    public void consumeOtpGenerated(@Payload Map<String,Object> payload){
        try {
            String transactionId = (String) payload.get("transactionId");
            String accountNumber = (String) payload.get("accountNumber");
            String otp = (String) payload.get("otp");
            String amount = payload.get("amount").toString();
            String reason = (String) payload.get("reason");

            sendAlert(accountNumber, "TRANSACTION VERIFICATION REQUEST",
                    String.format("Suspicious activity detected on your account. " +
                                    "Reason: %s. " +
                                    "A transaction of %s is pending verification. " +
                                    "Your OTP is: %s, valid for 5 minutes. " +
                                    "If this wasn't you, ignore this.",
                            reason, amount, otp));

        } catch (Exception e) {
            log.error("Error in sending otp notification: {}", e.getMessage(), e);
        }
    }



    @KafkaListener(topics ="transaction.completed")
    public void consumeTransactionCompleted(@Payload Map<String,Object> payload){
        try {
            String sender = (String) payload.get("senderAccountNumber");
            String receiver = (String) payload.get("receiverAccountNumber");
            String amount = payload.get("amount").toString();


            sendAlert(sender, "DEBIT ALERT",
                    String.format("%s debited from account %s and sent to account %s", amount, sender, receiver));
            sendAlert(receiver, "CREDIT ALERT",
                    String.format("%s credited to account %s from account %s", amount, receiver, sender));
        } catch (Exception e) {
            log.error("Error in Transaction Completed msg alert:{}",e.getMessage());
        }
    }

    @KafkaListener(topics = "fraud.detected")
    public void consumeFraudDetected(@Payload Map<String,Object> payload){
        try {
            String accountNumber = (String) payload.get("accountNumber");
            String reason = (String) payload.get("reason");

            sendAlert(accountNumber,"SUSPICIOUS ACTIVITY FOUND"
                    ,String.format("your Account %s has been blocked"+
                            "reason; %s",accountNumber,reason));
        } catch (Exception e) {
            log.error("Error in sending fraud detected alert:{}",e.getMessage());
        }
    }


    @KafkaListener(topics = "transaction.refunded")
    public void consumeTransactionRefunded(@Payload Map<String,Object> payload){
        try {
            String senderAccount = (String) payload.get("senderAccountNumber");
            String amount = payload.get("amount").toString();
            String reason = (String) payload.get("reason");


            sendAlert(senderAccount,"REFUND PROCESSED",
                    String.format("Your Transaction of %s has been cancelled, "+
                            "Reason: %s" +
                            ".%s has been refunded to %s",amount,reason,amount,senderAccount));

        } catch (Exception e) {
            log.error("Error in Transaction Refund msg alert");
        }
    }




    @KafkaListener(topics = "payment.completed")
    public void consumePaymentCompleted(@Payload Map<String, Object> payload) {
        try {
            String accountNumber = (String) payload.get("accountNumber");
            String amount = payload.get("amount").toString();
            String gatewayPaymentId = (String) payload.get("gatewayPaymentId");

            sendAlert(accountNumber, "PAYMENT SUCCESSFUL",
                    String.format("Payment of %s is completed. Payment ID: %s",
                            amount, gatewayPaymentId));

        }  catch (Exception e) {
        log.error("Error in Transaction Completed msg alert for payload: {}", payload, e);
    }
    }



    @KafkaListener(topics = "payment.failed")
    public void consumePaymentFailed(@Payload Map<String,Object> payload){
        try {
            String accountNumber = (String) payload.get("accountNumber");
            String amount = payload.get("amount").toString();

            sendAlert(accountNumber, "PAYMENT FAILED",
                    String.format("Payment of %s could not be processed. " +
                            "Try again or contact customer care.", amount));

        } catch (Exception e) {
            log.error("Error in sending payment Failed Notification :{}",e.getMessage());
        }
    }

    private void sendAlert(String accno,String subject, String msg) {

        log.info("--------------------------------------------------------");
        log.info("ACCOUNT: {}",accno);
        log.info("SUBJECT: {}",subject);
        log.info("MESSAGE:{}",msg);
        log.info("--------------------------------------------------------");
    }




}
