package com.project.paymentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@FeignClient(name = "Account-Service") //[cite: 45]
public interface AccountServiceClient {

    @PutMapping("/accounts/{accountNumber}/deduct")
    String deductBalance(@PathVariable("accountNumber") String accountNumber,
                         @RequestParam("amount") BigDecimal amount); //[cite: 1]

    @PutMapping("/accounts/{accountNumber}/credit")
    String creditBalance(@PathVariable("accountNumber") String accountNumber,
                         @RequestParam("amount") BigDecimal amount); //[cite: 1]
}