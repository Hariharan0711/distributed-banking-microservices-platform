package com.project.transactionservice.service;

import com.project.transactionservice.Repository.TransactioRepo;
import com.project.transactionservice.client.AccountServiceClient;
import com.project.transactionservice.dto.TransactionResponse;
import com.project.transactionservice.dto.TransferRequest;
import com.project.transactionservice.event.TransactionCompletedEvent;
import com.project.transactionservice.event.TransactionInitiatedEvent;
import com.project.transactionservice.exception.AccountNotFoundException;
import com.project.transactionservice.exception.TransactionNotFoundException;
import com.project.transactionservice.model.Transaction;
import com.project.transactionservice.model.TransactionStatus;
import com.project.transactionservice.model.TransactionType;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class TransactionService {

    private final TransactioRepo repo;
    private final AccountServiceClient accountServiceClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TransactionMapper mapper;
    private final RedisTemplate<String, String> redisTemplate;


    private static final String TRANSACTION_INITIATED_TOPIC = "transaction.initiated";
    private static final String TRANSACTION_COMPLETED_TOPIC = "transaction.completed";
    private static final String TRANSACTION_REFUNDED_TOPIC = "transaction.refunded";
    private static final String FRAUD_DETECTED_TOPIC = "fraud.detected";
    private static final String REFUND_REQUESTED = "refund.requested";


    public TransactionResponse transfer(TransferRequest request) {
        log.info("transfer from {} to {} amount:{}",
                request.getSenderAccountNumber(), request.getReceiverAccountNumber(), request.getAmount());

        if (request.getSenderAccountNumber().equals(request.getReceiverAccountNumber())) {
            throw new IllegalArgumentException("Sender and receiver cannot be the same account");
        }

        try {
            accountServiceClient.getAccount(request.getReceiverAccountNumber());
        } catch (Exception e) {
            throw new AccountNotFoundException("Receiver account not found: " + request.getReceiverAccountNumber());
        }


        Transaction saved = repo.save(Transaction.builder()
                .senderAccountNumber(request.getSenderAccountNumber())
                .receiverAccountNumber(request.getReceiverAccountNumber())
                .amount(request.getAmount())
                .type(TransactionType.TRANSFER)
                .status(TransactionStatus.PROCESSING)
                .description(request.getDescription())
                .referenceNumber(UUID.randomUUID().toString())
                .build());

        log.info("Transaction Saved: {}", saved.getId());

        try {
            accountServiceClient.deductBalance(request.getSenderAccountNumber(), request.getAmount());
        } catch (FeignException e) {
            String rawBody = e.contentUTF8();
            String cleanMessage = rawBody.replaceAll("^\\[Error:\\s*|\\]$", "")
                    .replace("Error:","");

            log.error("Deduct failed for transaction {}", saved.getId(), e);
            saved.setStatus(TransactionStatus.FAILED);
            saved.setFailureReason(cleanMessage.isBlank() ? "Could not deduct balance" : cleanMessage);
            repo.save(saved);
            return mapper.entityToResponse(saved);
        }
        saved.setStatus(TransactionStatus.PROCESSING);
        saved = repo.save(saved);

        TransactionInitiatedEvent event = TransactionInitiatedEvent.builder()
                .transactionId(saved.getId())
                .senderAccountNumber(saved.getSenderAccountNumber())
                .receiverAccountNumber(saved.getReceiverAccountNumber())
                .amount(saved.getAmount())
                .description(saved.getDescription()).build();

        kafkaTemplate.send(TRANSACTION_INITIATED_TOPIC, saved.getId(), event);
        log.info("Transcation Initiated Event Published: {}", saved.getId());

        return mapper.entityToResponse(saved);

    }

    public TransactionResponse getTransaction(String transactionId) {
        return mapper.entityToResponse(repo.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException("Transcation not found at this id:" + transactionId)));
    }

    public List<TransactionResponse> getTransactionHistory(String accountNo) {
        return repo.findBySenderAccountNumberOrReceiverAccountNumberOrderByCreatedAtDesc(accountNo,accountNo).stream()
                .map(mapper::entityToResponse).collect(Collectors.toList());
    }

    public TransactionResponse verifyotp(String transactionId, String otp) {

        log.info("OTP verification for transaction:{}", transactionId);

        Transaction transaction = repo.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException("NO transaction found at this is " + transactionId));

        if (transaction.getStatus() == TransactionStatus.FLAGGED) {
            log.info("Transaction {} was already refunded", transactionId);
            return mapper.entityToResponse(transaction);
        }

        if (transaction.getStatus() != TransactionStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException(
                    "Transaction is not waiting for verification. Status: " + transaction.getStatus());
        }

        if (repo.claim(transactionId, TransactionStatus.PENDING_VERIFICATION,
                TransactionStatus.PROCESSING) == 0) {
            throw new IllegalStateException("Transaction already handled");
        }

        String otpKey = "verification:otp:" + transactionId;
        String storedOtp = redisTemplate.opsForValue().get(otpKey);

        if (storedOtp == null) {
            log.warn("Otp expired for transaction:{}", transactionId);
            compensateTransaction(transaction, "OTP expired - Transaction cancelled and amount refunded");
            return mapper.entityToResponse(transaction);
        }
        if (!storedOtp.equals(otp)) {
            log.warn("wrong otp entered for transaction:{}", transactionId);
            redisTemplate.delete(otpKey);

            blockCompensateTransaction(transaction, "Wrong otp entered transaction cancelled" +
                    "And account blocked for Security Reason");
            return mapper.entityToResponse(transaction);
        }

        log.info("OTP verified ,completing transaction for transaction:{}", transactionId);
        redisTemplate.delete(otpKey);
        completeTransaction(transaction);
        return mapper.entityToResponse(transaction);
    }

    private void compensateTransaction(Transaction transaction, String reason) {
        log.warn("refunding {} amount:{}", transaction.
                getSenderAccountNumber(), transaction.getAmount());
        accountServiceClient.creditBalance(transaction.getSenderAccountNumber(), transaction.getAmount());
        transaction.setStatus(TransactionStatus.FLAGGED);
        transaction.setFailureReason(reason
                + "compensation Executed and amount refunded at " + LocalDateTime.now());

        repo.save(transaction);
        Map<String, Object> refundEvent = new HashMap<>();
        refundEvent.put("transactionId", transaction.getId());
        refundEvent.put("senderAccountNumber", transaction.getSenderAccountNumber());
        refundEvent.put("amount", transaction.getAmount());
        refundEvent.put("reason", reason);

        kafkaTemplate.send(TRANSACTION_REFUNDED_TOPIC, transaction.getId(), refundEvent);
    }

    private void blockCompensateTransaction(Transaction transaction, String reason) {
        compensateTransaction(transaction,reason);
        Map<String, Object> fraudEvent = new HashMap<>();
        fraudEvent.put("transactionId", transaction.getId());
        fraudEvent.put("accountNumber", transaction.getSenderAccountNumber());
        fraudEvent.put("reason", reason);
        kafkaTemplate.send(FRAUD_DETECTED_TOPIC,transaction.getSenderAccountNumber(),fraudEvent);
        log.warn("fraud-detected published account :{} will be blocked",transaction.getSenderAccountNumber());
    }

    private void completeTransaction(Transaction transaction) {
        transaction.setCompletedAt(LocalDateTime.now());
        transaction.setStatus(TransactionStatus.COMPLETED);
        repo.save(transaction);

        TransactionCompletedEvent completedEvent = TransactionCompletedEvent.builder()
                .transactionId(transaction.getId())
                .senderAccountNumber(transaction.getSenderAccountNumber())
                .receiverAccountNumber(transaction.getReceiverAccountNumber())
                .amount(transaction.getAmount())
                .description(transaction.getDescription()).build();

        kafkaTemplate.send(TRANSACTION_COMPLETED_TOPIC,transaction.getId(),completedEvent);
        log.info("Transaction:{} completed", transaction.getId());
    }




    public void processCleanResult(String transactionId) {
        Transaction transaction = repo.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException("Transcation not found at this id:" + transactionId));
        if(transaction.getStatus() != TransactionStatus.PROCESSING){
            log.warn("Transaction:{} not processing",transactionId);
            return;
        }
        completeTransaction(transaction);
    }



    @Scheduled(fixedDelay = 30_000)
    public void refundExpiredOtpTransactions() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(6);

        List<Transaction> expiredTransactions = repo
                .findByStatusAndCreatedAtBefore(TransactionStatus.PENDING_VERIFICATION, cutoff);

        for (Transaction txn : expiredTransactions) {

            if (repo.claim(txn.getId(), TransactionStatus.PENDING_VERIFICATION,
                    TransactionStatus.FLAGGED) == 0) {
                continue;
            }

            log.info("OTP timed out for transaction {}. Publishing refund of {} to sender {}",
                    txn.getId(), txn.getAmount(), txn.getSenderAccountNumber());

            txn.setStatus(TransactionStatus.FLAGGED);
            txn.setFailureReason("OTP verification timed out - amount refunded");
            repo.save(txn);
            redisTemplate.delete("verification:otp:" + txn.getId());

            Map<String, Object> event = new HashMap<>();
            event.put("transactionId", txn.getId());
            event.put("senderAccountNumber", txn.getSenderAccountNumber());
            event.put("amount", txn.getAmount());
            event.put("reason", "OTP verification timed out after 5 minutes");

            kafkaTemplate.send(TRANSACTION_REFUNDED_TOPIC, txn.getId(), event);
            kafkaTemplate.send(REFUND_REQUESTED, txn.getId(), event);
        }
    }

}
