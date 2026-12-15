package com.tiba.accountservice.mapper;

import com.tiba.accountservice.domain.Account;
import com.tiba.accountservice.domain.AccountTransaction;
import com.tiba.accountservice.domain.TransactionType;
import com.tiba.accountservice.dto.AccountTransactionResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AccountTransactionMapperTest {

    private final AccountTransactionMapper mapper = Mappers.getMapper(AccountTransactionMapper.class);

    @Test
    void shouldMapAccountTransactionToResponse() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 12, 14, 23, 15);
        Account account = Account.builder().id("acc-uuid-1").build();
        AccountTransaction transaction = AccountTransaction.builder()
                .id(12L)
                .dateTime(dateTime)
                .amount(500.0)
                .type(TransactionType.CREDIT)
                .account(account)
                .build();

        AccountTransactionResponse response = mapper.toAccountTransactionResponse(transaction);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.dateTime()).isEqualTo(dateTime);
        assertThat(response.amount()).isEqualTo(500.0);
        assertThat(response.type()).isEqualTo(TransactionType.CREDIT);
        assertThat(response.accountId()).isEqualTo("acc-uuid-1");
    }

    @Test
    void shouldReturnNullWhenTransactionIsNull() {
        assertThat(mapper.toAccountTransactionResponse(null)).isNull();
    }
}
