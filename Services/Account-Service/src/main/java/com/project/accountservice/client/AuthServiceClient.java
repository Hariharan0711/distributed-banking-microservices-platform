package com.project.accountservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "Auth-Service")
public interface AuthServiceClient {

    @PostMapping("/auth/internal/assign-account")
    void assignAccountNumber(@RequestBody AssignAccountRequest request);

    record AssignAccountRequest(String email, String accountNumber) {}
}