package com.tiba.accountservice.mapper;

import com.tiba.accountservice.domain.Account;
import com.tiba.accountservice.domain.AccountStatus;
import com.tiba.accountservice.domain.AccountType;
import com.tiba.accountservice.dto.AccountResponse;
import com.tiba.accountservice.dto.CreateAccountRequest;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AccountMapperTest {

    private final AccountMapper accountMapper = Mappers.getMapper(AccountMapper.class);

    @Test
    void shouldMapCreateAccountRequestToAccount() {
        CreateAccountRequest request = new CreateAccountRequest(
                1500.0,
                AccountType.CURRENT_ACCOUNT,
                "  EUR  ",
                42L
        );

        Account account = accountMapper.toAccount(request);

        assertThat(account).isNotNull();
        assertThat(account.getId()).isNull();
        assertThat(account.getCreatedAt()).isNull();
        assertThat(account.getStatus()).isNull();
        assertThat(account.getBalance()).isEqualTo(1500.0);
        assertThat(account.getType()).isEqualTo(AccountType.CURRENT_ACCOUNT);
        assertThat(account.getCurrency()).isEqualTo("EUR");
        assertThat(account.getCustomerId()).isEqualTo(42L);
    }

    @Test
    void shouldReturnNullWhenRequestIsNull() {
        assertThat(accountMapper.toAccount(null)).isNull();
    }

    @Test
    void shouldMapAccountToAccountResponse() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 14, 23, 0);
        Account account = Account.builder()
                .id("acc-123")
                .createdAt(createdAt)
                .balance(3000.0)
                .type(AccountType.SAVING_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("MAD")
                .customerId(7L)
                .build();

        AccountResponse response = accountMapper.toAccountResponse(account);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo("acc-123");
        assertThat(response.createdAt()).isEqualTo(createdAt);
        assertThat(response.balance()).isEqualTo(3000.0);
        assertThat(response.type()).isEqualTo(AccountType.SAVING_ACCOUNT);
        assertThat(response.status()).isEqualTo(AccountStatus.CREATED);
        assertThat(response.currency()).isEqualTo("MAD");
        assertThat(response.customerId()).isEqualTo(7L);
    }

    @Test
    void shouldReturnNullWhenAccountIsNull() {
        assertThat(accountMapper.toAccountResponse(null)).isNull();
    }

    @Test
    void shouldMapAccountListToAccountResponseList() {
        Account acc1 = Account.builder()
                .id("acc-1")
                .balance(100.0)
                .type(AccountType.CURRENT_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("MAD")
                .customerId(1L)
                .build();
        Account acc2 = Account.builder()
                .id("acc-2")
                .balance(200.0)
                .type(AccountType.SAVING_ACCOUNT)
                .status(AccountStatus.ACTIVATED)
                .currency("EUR")
                .customerId(1L)
                .build();

        List<AccountResponse> responses = accountMapper.toAccountResponseList(List.of(acc1, acc2));

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(AccountResponse::id).containsExactly("acc-1", "acc-2");
        assertThat(accountMapper.toAccountResponseList(List.of())).isEmpty();
        assertThat(accountMapper.toAccountResponseList(null)).isNull();
    }
}
