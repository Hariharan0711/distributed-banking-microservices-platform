package com.project.transactionservice.controller;


import com.project.transactionservice.dto.OtpVerifyRequest;
import com.project.transactionservice.dto.TransactionResponse;
import com.project.transactionservice.dto.TransferRequest;
import com.project.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/transaction")
public class TransactionController {

    private final TransactionService service;


    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.transfer(request));
    }


    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(@PathVariable String transactionId){
        return ResponseEntity.ok().body(service.getTransaction(transactionId));
    }

    @GetMapping("/account/{AccountNo}")
    public ResponseEntity<List<TransactionResponse>> getTransactionHistory(@PathVariable String AccountNo){
        return ResponseEntity.ok().body(service.getTransactionHistory(AccountNo));
    }


    @PostMapping("/{transactionId}/verify")
    public ResponseEntity<TransactionResponse> verifyOtp(@PathVariable String transactionId,
                                                         @Valid @RequestBody OtpVerifyRequest request) {
        log.info("OTP verification request - transaction:{}",transactionId);
        return ResponseEntity.ok(service.verifyotp(transactionId, request.getOtp()));
    }






}
