package com.project.frauddetectionservice.client;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;

@FeignClient(name = "Account-Service")
public interface AccountServiceClient {

        @GetMapping("/internal/accounts/{accountNumber}/balance")
        BigDecimal getBalance(@PathVariable("accountNumber") String accNo);

}
