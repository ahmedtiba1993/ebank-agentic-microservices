package com.tiba.accountservice.dto;

import com.tiba.accountservice.domain.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateAccountRequest(
        @PositiveOrZero(message = "INITIAL_BALANCE_MUST_BE_ZERO_OR_POSITIVE")
        double balance,
        @NotNull(message = "ACCOUNT_TYPE_IS_REQUIRED")
        AccountType type,
        @NotBlank(message = "CURRENCY_IS_REQUIRED")
        String currency,
        @NotNull(message = "CUSTOMER_ID_IS_REQUIRED")
        Long customerId
) {
    public CreateAccountRequest {
        currency = currency != null ? currency.trim() : null;
    }
}
