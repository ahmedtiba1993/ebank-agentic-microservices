package com.tiba.accountservice.mcp;

import com.tiba.accountservice.domain.AccountType;
import com.tiba.accountservice.dto.AccountResponse;
import com.tiba.accountservice.dto.AccountTransactionResponse;
import com.tiba.accountservice.dto.CreateAccountRequest;
import com.tiba.accountservice.dto.CreditAccountRequest;
import com.tiba.accountservice.dto.DebitAccountRequest;
import com.tiba.accountservice.service.AccountService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Component
@Validated
@RequiredArgsConstructor
public class AccountMcpTools {

    private final AccountService accountService;

    @McpTool(
            name = "saveNewAccount",
            description = "Create and save a new bank account, returning the generated account ID"
    )
    public String saveNewAccount(
            @McpToolParam(description = "Initial account balance (must be zero or positive)")
            @PositiveOrZero(message = "INITIAL_BALANCE_MUST_BE_ZERO_OR_POSITIVE")
            double balance,

            @McpToolParam(description = "Account type: CURRENT_ACCOUNT or SAVING_ACCOUNT")
            @NotNull(message = "ACCOUNT_TYPE_IS_REQUIRED")
            AccountType type,

            @McpToolParam(description = "Account currency code (e.g. MAD, EUR, USD)")
            @NotBlank(message = "CURRENCY_IS_REQUIRED")
            String currency,

            @McpToolParam(description = "Numeric ID of the customer who owns the account")
            @NotNull(message = "CUSTOMER_ID_IS_REQUIRED")
            Long customerId
    ) {
        CreateAccountRequest request = new CreateAccountRequest(balance, type, currency, customerId);
        return accountService.saveNewAccount(request);
    }

    @McpTool(
            name = "getAccountById",
            description = "Retrieve bank account details by account ID"
    )
    public AccountResponse getAccountById(
            @McpToolParam(description = "Unique identifier of the bank account")
            @NotBlank(message = "ACCOUNT_ID_IS_REQUIRED")
            String id
    ) {
        return accountService.getAccountById(id);
    }

    @McpTool(
            name = "getAccountsByCustomerId",
            description = "List all bank accounts belonging to a customer"
    )
    public List<AccountResponse> getAccountsByCustomerId(
            @McpToolParam(description = "Numeric ID of the customer (must be positive)")
            @NotNull(message = "CUSTOMER_ID_IS_REQUIRED")
            @Positive(message = "CUSTOMER_ID_MUST_BE_POSITIVE")
            Long customerId
    ) {
        return accountService.getAccountsByCustomerId(customerId);
    }

    @McpTool(
            name = "creditAccount",
            description = "Credit a bank account with a positive amount and return the recorded transaction"
    )
    public AccountTransactionResponse creditAccount(
            @McpToolParam(description = "Unique identifier of the account to credit")
            @NotBlank(message = "ACCOUNT_ID_IS_REQUIRED")
            String accountId,

            @McpToolParam(description = "Amount to credit (must be strictly positive)")
            @Positive(message = "AMOUNT_MUST_BE_POSITIVE")
            double amount
    ) {
        return accountService.credit(new CreditAccountRequest(accountId, amount));
    }

    @McpTool(
            name = "debitAccount",
            description = "Debit a bank account with a positive amount and return the recorded transaction"
    )
    public AccountTransactionResponse debitAccount(
            @McpToolParam(description = "Unique identifier of the account to debit")
            @NotBlank(message = "ACCOUNT_ID_IS_REQUIRED")
            String accountId,

            @McpToolParam(description = "Amount to debit (must be strictly positive)")
            @Positive(message = "AMOUNT_MUST_BE_POSITIVE")
            double amount
    ) {
        return accountService.debit(new DebitAccountRequest(accountId, amount));
    }
}
