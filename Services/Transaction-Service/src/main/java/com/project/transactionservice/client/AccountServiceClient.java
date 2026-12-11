package com.project.transactionservice.client;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.Map;

@FeignClient(name ="Account-Service")
public interface AccountServiceClient {

    @PutMapping("/accounts/{accountNumber}/deduct")
    String deductBalance(@PathVariable String accountNumber,
                         @RequestParam BigDecimal amount);

    @GetMapping("/accounts/{accountNumber}")
    Map<String, Object> getAccount(@PathVariable("accountNumber") String accountNumber);

    
    @PutMapping("/accounts/{accountNumber}/credit")
    ResponseEntity<String> creditBalance(@PathVariable String accountNumber,
                                         @RequestParam BigDecimal amount);
}
