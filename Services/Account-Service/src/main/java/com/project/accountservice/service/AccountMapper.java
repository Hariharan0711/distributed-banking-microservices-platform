package com.project.accountservice.service;


import com.project.accountservice.dto.AccountResponse;
import com.project.accountservice.model.Account;
import org.springframework.stereotype.Service;

@Service
public class AccountMapper {

    public AccountResponse accToResponse(Account account){

        return AccountResponse.builder()
                .id(account.getId())
                .accountNumber(account.getAccountNumber())
                .phone(account.getPhone())
                .holderName(account.getHolderName())
                .email(account.getEmail())
                .accountType(account.getAccountType())
                .status(account.getStatus())
                .balance(account.getBalance())
                .dailyTransactionLimit(account.getDailyTransactionLimit())
                .createdAt(account.getCreatedAt()).build();

    }
}
