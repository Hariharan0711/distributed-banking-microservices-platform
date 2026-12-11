package com.project.paymentservice.controller;


import com.project.paymentservice.dto.CreatePaymentRequest;
import com.project.paymentservice.dto.PaymentOrderResponse;
import com.project.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/payments")
@Slf4j
@RequiredArgsConstructor
public class PaymentController{


    private final PaymentService service;


    @PostMapping("/create-payment")
    public ResponseEntity<PaymentOrderResponse> createPayment(@Valid @RequestBody CreatePaymentRequest request)  {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createPayment(request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody Map<String,Object> payload){

        service.handlewebhook(payload);
        return ResponseEntity.ok("Webhook Proccesed");

    }


}
