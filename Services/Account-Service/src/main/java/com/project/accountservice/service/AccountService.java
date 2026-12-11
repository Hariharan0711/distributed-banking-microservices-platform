package com.project.accountservice.service;


import com.project.accountservice.Repository.AccountRepo;
import com.project.accountservice.client.AuthServiceClient;
import com.project.accountservice.dto.AccountCreationRequest;
import com.project.accountservice.dto.AccountResponse;
import com.project.accountservice.exception.AccountNotFoundException;
import com.project.accountservice.exception.EmailAlreadyExistException;
import com.project.accountservice.model.Account;
import com.project.accountservice.model.AccountStatus;
import com.project.accountservice.model.AccountType;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {


    private final AccountRepo repo;
    private final AccountMapper mapper;
    private static final SecureRandom random = new SecureRandom();
    private final AuthServiceClient authServiceClient;


    public AccountResponse createAccount(Jwt jwt, AccountCreationRequest request) {
        String email = jwt.getSubject();

        log.info("Creating Account for : {}", email);

        if (repo.existsByEmail(email)) {
            throw new EmailAlreadyExistException("Account Already Exists for email: " + email);
        }

        Account account = Account.builder()
                .phone(request.getPhone())
                .holderName(request.getHolderName())
                .email(email)
                .accountType(request.getAccountType())
                .status(AccountStatus.ACTIVE)
                .balance(request.getInitialDeposit())
                .accountNumber(generateAccNo())
                .dailyTransactionLimit(request.getAccountType() == AccountType.SAVINGS
                        ? new BigDecimal("100000") : new BigDecimal("500000"))
                .build();

        Account savedAcc = repo.save(account);
        log.info("Account created :{}", savedAcc.getAccountNumber());

        try {
            authServiceClient.assignAccountNumber(
                    new AuthServiceClient.AssignAccountRequest(email, savedAcc.getAccountNumber())
            );
        } catch (Exception ex) {
            log.warn("Account {} created, but failed to sync accountNumber to auth-service for {}: {}",
                    savedAcc.getAccountNumber(), email, ex.getMessage());
        }
        return mapper.accToResponse(savedAcc);
    }

    private String generateAccNo() {
        String accNo;
        do{
            long number = random.nextLong(1_000_000_000_000L);
            accNo = String.format("%012d",number);
        }while(repo.existsByAccountNumber(accNo));
        return accNo;
    }

    public AccountResponse getAccount(String accountNumber) {
        Account account =  repo.findByAccountNumber(accountNumber).orElseThrow(
                ()-> new AccountNotFoundException("No account found at this AccountNumber:" + accountNumber));
        return mapper.accToResponse(account);
    }

    public BigDecimal getBalance(String accountNumber) {
        Account account =  repo.findByAccountNumber(accountNumber).orElseThrow(
                ()-> new AccountNotFoundException("No account found at this AccountNumber:" + accountNumber));
        return account.getBalance();
    }

    @Transactional
    public void blockAccount(String accountNumber) {
        log.info("blocking Account: {}",accountNumber);
        Account account =  repo.findByAccountNumber(accountNumber).orElseThrow(
                ()-> new AccountNotFoundException("No account found at this AccountNumber:" + accountNumber));
        account.setStatus(AccountStatus.BLOCKED);
        repo.save(account);
        log.info("blocked Account : {}",accountNumber);
    }

    @Transactional
    public void deductBalance(String accountNumber, BigDecimal amount) {
        log.info("Detucting balance: {} from Account: {}",amount,accountNumber);

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        Account account =  repo.findByAccountNumber(accountNumber).orElseThrow(
                ()-> new AccountNotFoundException("No account found at this AccountNumber:" + accountNumber));

        if (account.getStatus() != AccountStatus.ACTIVE)
        {
            throw  new RuntimeException("ACCOUNT IS NOT ACTIVE");
        }
        if (account.getBalance().compareTo(amount) < 0){
            throw new RuntimeException("Insuuficient Balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        repo.save(account);
        log.info("Balance detucted , New Balance:{}",account.getBalance());
    }

    @Transactional
    public void creditBalance(String accountNumber, BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        log.info("Crediting balance: {} from Account: {}",amount,accountNumber);

        Account account =  repo.findByAccountNumber(accountNumber).orElseThrow(
                ()-> new AccountNotFoundException("No account found at this AccountNumber:" + accountNumber));

        account.setBalance(account.getBalance().add(amount));
        repo.save(account);
        log.info("Balance Credited, New Balance:{}",account.getBalance());
    }
}
