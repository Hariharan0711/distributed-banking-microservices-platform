package com.project.accountservice.controller;
import com.project.accountservice.dto.AccountCreationRequest;
import com.project.accountservice.dto.AccountResponse;
import com.project.accountservice.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private final AccountService service;

    @PostMapping("/create-account")
    public ResponseEntity<AccountResponse> createAccount(@AuthenticationPrincipal Jwt jwt,@Valid
                                                             @RequestBody AccountCreationRequest request){

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createAccount(jwt,request));
    }


        @GetMapping("/me")
        public String currentUser(@AuthenticationPrincipal Jwt jwt) {
            String email = jwt.getSubject();
            Long userId = jwt.getClaim("userId");
            return "Authenticated user: " + email + " (id=" + userId + ")";
        }



    @GetMapping("/{accountNumber}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable String accountNumber){
        return ResponseEntity.ok(service.getAccount(accountNumber));
    }


    @GetMapping("/{accountNumber}/balance")
    public ResponseEntity<BigDecimal> getBalance(@PathVariable String accountNumber){
        return ResponseEntity.ok(service.getBalance(accountNumber));
    }


    @PutMapping("/{accountNumber}/block")
    public ResponseEntity<String> blockAccount(@PathVariable String accountNumber){
        service.blockAccount(accountNumber);
        return ResponseEntity.ok("Account blocked Succesfully");
    }


    @PutMapping("/{accountNumber}/deduct")
    public ResponseEntity<String> deductBalance(@PathVariable String accountNumber,
                                                @RequestParam BigDecimal amount){
        service.deductBalance(accountNumber,amount);
        return ResponseEntity.ok("Amount detucted Succesfully");
    }


    @PutMapping("/{accountNumber}/credit")
    public ResponseEntity<String> creditBalance(@PathVariable String accountNumber,
                                                @RequestParam BigDecimal amount){
        service.creditBalance(accountNumber,amount);
        return ResponseEntity.ok("Amount Credicted Succesfully");
    }

}