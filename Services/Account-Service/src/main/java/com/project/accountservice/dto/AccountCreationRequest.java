package com.project.accountservice.dto;


import com.project.accountservice.model.AccountType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountCreationRequest {

    @NotBlank(message = "Name is required")
    private String holderName;



    @NotBlank(message = "phone no is required")
    private String phone;

    @NotNull(message = "AccountType is required")
    private AccountType accountType;

    @NotNull(message = "Initial deposit is required")
    @Positive(message = "Deposit cant be negative")
    private BigDecimal initialDeposit;
}
