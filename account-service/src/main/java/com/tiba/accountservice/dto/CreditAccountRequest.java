package com.tiba.accountservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreditAccountRequest(
        @NotBlank(message = "ACCOUNT_ID_IS_REQUIRED")
        String accountId,
        @Positive(message = "AMOUNT_MUST_BE_POSITIVE")
        double amount
) {
    public CreditAccountRequest {
        accountId = accountId != null ? accountId.trim() : null;
    }
}
