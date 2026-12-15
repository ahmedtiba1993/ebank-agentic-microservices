package com.tiba.accountservice.dto;

import com.tiba.accountservice.domain.TransactionType;

import java.time.LocalDateTime;

public record AccountTransactionResponse(
        Long id,
        LocalDateTime dateTime,
        double amount,
        TransactionType type,
        String accountId
) {
}
