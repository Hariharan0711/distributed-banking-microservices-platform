package com.project.paymentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "Payment-gateway")
public interface PaymentGatewayClient {

    @PostMapping("/payment.gateway/process")
    Map<String, Object> processMockPayment(@RequestBody Map<String, Object> paymentDetails);
}
