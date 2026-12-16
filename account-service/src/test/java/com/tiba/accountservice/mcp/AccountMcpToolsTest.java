package com.tiba.accountservice.mcp;

import com.tiba.accountservice.domain.AccountStatus;
import com.tiba.accountservice.domain.AccountType;
import com.tiba.accountservice.domain.TransactionType;
import com.tiba.accountservice.dto.AccountResponse;
import com.tiba.accountservice.dto.AccountTransactionResponse;
import com.tiba.accountservice.dto.CreateAccountRequest;
import com.tiba.accountservice.dto.CreditAccountRequest;
import com.tiba.accountservice.dto.DebitAccountRequest;
import com.tiba.accountservice.service.AccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.mcp.annotation.method.tool.utils.McpJsonSchemaGenerator;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountMcpToolsTest {

    @Mock
    private AccountService accountService;

    @InjectMocks
    private AccountMcpTools accountMcpTools;

    @Test
    void saveNewAccountShouldBuildCreateAccountRequestAndDelegateToService() {
        when(accountService.saveNewAccount(any(CreateAccountRequest.class))).thenReturn("acc-uuid-1");

        String accountId = accountMcpTools.saveNewAccount(1500.0, AccountType.CURRENT_ACCOUNT, " MAD ", 10L);

        assertThat(accountId).isEqualTo("acc-uuid-1");

        ArgumentCaptor<CreateAccountRequest> captor = ArgumentCaptor.forClass(CreateAccountRequest.class);
        verify(accountService).saveNewAccount(captor.capture());
        assertThat(captor.getValue().balance()).isEqualTo(1500.0);
        assertThat(captor.getValue().type()).isEqualTo(AccountType.CURRENT_ACCOUNT);
        assertThat(captor.getValue().currency()).isEqualTo("MAD");
        assertThat(captor.getValue().customerId()).isEqualTo(10L);
    }

    @Test
    void getAccountByIdShouldDelegateToService() {
        AccountResponse expected = new AccountResponse(
                "acc-uuid-1",
                LocalDateTime.of(2026, 12, 15, 10, 0),
                2000.0,
                AccountType.SAVING_ACCOUNT,
                AccountStatus.CREATED,
                "EUR",
                5L
        );
        when(accountService.getAccountById("acc-uuid-1")).thenReturn(expected);

        AccountResponse result = accountMcpTools.getAccountById("acc-uuid-1");

        assertThat(result).isEqualTo(expected);
        verify(accountService).getAccountById("acc-uuid-1");
    }

    @Test
    void getAccountsByCustomerIdShouldDelegateToService() {
        List<AccountResponse> expected = List.of(
                new AccountResponse("acc-1", LocalDateTime.now(), 1000.0, AccountType.CURRENT_ACCOUNT, AccountStatus.CREATED, "MAD", 7L)
        );
        when(accountService.getAccountsByCustomerId(7L)).thenReturn(expected);

        List<AccountResponse> result = accountMcpTools.getAccountsByCustomerId(7L);

        assertThat(result).isEqualTo(expected);
        verify(accountService).getAccountsByCustomerId(7L);
    }

    @Test
    void creditAccountShouldBuildCreditAccountRequestAndDelegateToService() {
        AccountTransactionResponse expected = new AccountTransactionResponse(
                1L, LocalDateTime.now(), 500.0, TransactionType.CREDIT, "acc-uuid-1"
        );
        when(accountService.credit(any(CreditAccountRequest.class))).thenReturn(expected);

        AccountTransactionResponse result = accountMcpTools.creditAccount(" acc-uuid-1 ", 500.0);

        assertThat(result).isEqualTo(expected);

        ArgumentCaptor<CreditAccountRequest> captor = ArgumentCaptor.forClass(CreditAccountRequest.class);
        verify(accountService).credit(captor.capture());
        assertThat(captor.getValue().accountId()).isEqualTo("acc-uuid-1");
        assertThat(captor.getValue().amount()).isEqualTo(500.0);
    }

    @Test
    void debitAccountShouldBuildDebitAccountRequestAndDelegateToService() {
        AccountTransactionResponse expected = new AccountTransactionResponse(
                2L, LocalDateTime.now(), 300.0, TransactionType.DEBIT, "acc-uuid-1"
        );
        when(accountService.debit(any(DebitAccountRequest.class))).thenReturn(expected);

        AccountTransactionResponse result = accountMcpTools.debitAccount(" acc-uuid-1 ", 300.0);

        assertThat(result).isEqualTo(expected);

        ArgumentCaptor<DebitAccountRequest> captor = ArgumentCaptor.forClass(DebitAccountRequest.class);
        verify(accountService).debit(captor.capture());
        assertThat(captor.getValue().accountId()).isEqualTo("acc-uuid-1");
        assertThat(captor.getValue().amount()).isEqualTo(300.0);
    }

    @Test
    void saveNewAccountShouldGenerateFlatJsonSchemaWithDescriptions() throws NoSuchMethodException {
        Method method = AccountMcpTools.class.getMethod(
                "saveNewAccount", double.class, AccountType.class, String.class, Long.class
        );

        String schema = McpJsonSchemaGenerator.generateForMethodInput(method);

        assertThat(schema)
                .contains("\"balance\"")
                .contains("\"type\"")
                .contains("\"currency\"")
                .contains("\"customerId\"")
                .contains("Initial account balance (must be zero or positive)")
                .contains("Account type: CURRENT_ACCOUNT or SAVING_ACCOUNT")
                .contains("Account currency code (e.g. MAD, EUR, USD)")
                .contains("Numeric ID of the customer who owns the account");
    }
}
