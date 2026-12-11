package com.project.paymentgateway.controller;


import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/payment.gateway")
public class PaymentGatewayController {

    @PostMapping("/process")
    public ResponseEntity<Map<String,Object>> processPayment(@RequestBody Map<String,Object> request){
        String paymentId = "pay_mock_" + UUID.randomUUID().toString().substring(0,10);

        BigDecimal amount = new BigDecimal(request.get("amount").toString());
        boolean declined = amount.compareTo(new BigDecimal("100000")) > 0;

        return ResponseEntity.ok(Map.of(
                "Payment_ID", paymentId,
                "status", declined ? "FAILED" : "SUCCESS",
                "message", declined ? "Payment declined" : "Payment processed successfully"));
    }


}
