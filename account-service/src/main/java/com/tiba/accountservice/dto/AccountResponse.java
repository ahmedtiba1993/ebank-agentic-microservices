package com.tiba.accountservice.dto;

import com.tiba.accountservice.domain.AccountStatus;
import com.tiba.accountservice.domain.AccountType;

import java.time.LocalDateTime;

public record AccountResponse(
        String id,
        LocalDateTime createdAt,
        double balance,
        AccountType type,
        AccountStatus status,
        String currency,
        Long customerId
) {
}
