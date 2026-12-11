package com.project.paymentservice.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;

@Data@NoArgsConstructor@AllArgsConstructor@Builder
public class CreatePaymentRequest {

    @NotBlank(message = "Account Number is required")
    private String accountNumber;

    @NotNull(message = "amount is required")
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;

    private String description;

}
