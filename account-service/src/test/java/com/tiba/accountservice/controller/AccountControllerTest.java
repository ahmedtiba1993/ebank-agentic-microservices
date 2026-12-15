package com.tiba.accountservice.controller;

import com.tiba.accountservice.domain.AccountStatus;
import com.tiba.accountservice.domain.AccountType;
import com.tiba.accountservice.domain.TransactionType;
import com.tiba.accountservice.dto.AccountResponse;
import com.tiba.accountservice.dto.AccountTransactionResponse;
import com.tiba.accountservice.dto.CreateAccountRequest;
import com.tiba.accountservice.dto.CreditAccountRequest;
import com.tiba.accountservice.dto.DebitAccountRequest;
import com.tiba.accountservice.exception.AccountBlockedException;
import com.tiba.accountservice.exception.AccountNotFoundException;
import com.tiba.accountservice.exception.InsufficientBalanceException;
import com.tiba.accountservice.service.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private AccountService accountService;

    @Test
    void createAccountShouldReturn201WithGeneratedId() throws Exception {
        CreateAccountRequest request = new CreateAccountRequest(1500.0, AccountType.CURRENT_ACCOUNT, "MAD", 1L);
        when(accountService.saveNewAccount(any(CreateAccountRequest.class))).thenReturn("acc-uuid-1");

        mockMvc.perform(post("/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("acc-uuid-1"));
    }

    @Test
    void createAccountShouldReturn400WhenRequestIsInvalid() throws Exception {
        String invalidJson = """
                {
                  "balance": -10.0,
                  "type": null,
                  "currency": "   ",
                  "customerId": null
                }
                """;

        mockMvc.perform(post("/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.messages", containsInAnyOrder(
                        "INITIAL_BALANCE_MUST_BE_ZERO_OR_POSITIVE",
                        "ACCOUNT_TYPE_IS_REQUIRED",
                        "CURRENCY_IS_REQUIRED",
                        "CUSTOMER_ID_IS_REQUIRED"
                )));

        verify(accountService, never()).saveNewAccount(any());
    }

    @Test
    void getAccountByIdShouldReturn200WhenFound() throws Exception {
        AccountResponse response = new AccountResponse(
                "acc-uuid-1",
                LocalDateTime.of(2026, 12, 14, 23, 45),
                1700.0,
                AccountType.CURRENT_ACCOUNT,
                AccountStatus.CREATED,
                "MAD",
                1L
        );
        when(accountService.getAccountById("acc-uuid-1")).thenReturn(response);

        mockMvc.perform(get("/accounts/acc-uuid-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("acc-uuid-1"))
                .andExpect(jsonPath("$.balance").value(1700.0))
                .andExpect(jsonPath("$.type").value("CURRENT_ACCOUNT"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.currency").value("MAD"))
                .andExpect(jsonPath("$.customerId").value(1));
    }

    @Test
    void getAccountByIdShouldReturn404WhenNotFound() throws Exception {
        when(accountService.getAccountById("unknown-id")).thenThrow(new AccountNotFoundException("ACCOUNT_NOT_FOUND"));

        mockMvc.perform(get("/accounts/unknown-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.messages", hasItem("ACCOUNT_NOT_FOUND")));
    }

    @Test
    void getAccountsByCustomerIdShouldReturn200WithList() throws Exception {
        List<AccountResponse> responses = List.of(
                new AccountResponse("acc-1", LocalDateTime.now(), 1700.0, AccountType.CURRENT_ACCOUNT, AccountStatus.CREATED, "MAD", 1L),
                new AccountResponse("acc-2", LocalDateTime.now(), 5000.0, AccountType.SAVING_ACCOUNT, AccountStatus.CREATED, "EUR", 1L)
        );
        when(accountService.getAccountsByCustomerId(1L)).thenReturn(responses);

        mockMvc.perform(get("/accounts/customer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("acc-1"))
                .andExpect(jsonPath("$[1].id").value("acc-2"));
    }

    @Test
    void getAccountsByCustomerIdShouldReturn400WhenCustomerIdIsNotPositive() throws Exception {
        mockMvc.perform(get("/accounts/customer/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.messages", hasItem("CUSTOMER_ID_MUST_BE_POSITIVE")));

        verify(accountService, never()).getAccountsByCustomerId(any());
    }

    @Test
    void creditShouldReturn200WithTransactionResponse() throws Exception {
        CreditAccountRequest request = new CreditAccountRequest("acc-uuid-1", 500.0);
        AccountTransactionResponse response = new AccountTransactionResponse(
                4L,
                LocalDateTime.of(2026, 12, 14, 23, 46),
                500.0,
                TransactionType.CREDIT,
                "acc-uuid-1"
        );
        when(accountService.credit(any(CreditAccountRequest.class))).thenReturn(response);

        mockMvc.perform(post("/accounts/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.amount").value(500.0))
                .andExpect(jsonPath("$.type").value("CREDIT"))
                .andExpect(jsonPath("$.accountId").value("acc-uuid-1"));
    }

    @Test
    void creditShouldReturn400WhenAmountIsNotPositive() throws Exception {
        String invalidJson = """
                {
                  "accountId": "acc-uuid-1",
                  "amount": -50.0
                }
                """;

        mockMvc.perform(post("/accounts/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages", hasItem("AMOUNT_MUST_BE_POSITIVE")));

        verify(accountService, never()).credit(any());
    }

    @Test
    void creditShouldReturn409WhenAccountIsBlocked() throws Exception {
        CreditAccountRequest request = new CreditAccountRequest("acc-blocked", 100.0);
        when(accountService.credit(any(CreditAccountRequest.class)))
                .thenThrow(new AccountBlockedException("ACCOUNT_IS_BLOCKED"));

        mockMvc.perform(post("/accounts/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.messages", hasItem("ACCOUNT_IS_BLOCKED")));
    }

    @Test
    void debitShouldReturn200WithTransactionResponse() throws Exception {
        DebitAccountRequest request = new DebitAccountRequest("acc-uuid-1", 300.0);
        AccountTransactionResponse response = new AccountTransactionResponse(
                5L,
                LocalDateTime.of(2026, 12, 14, 23, 47),
                300.0,
                TransactionType.DEBIT,
                "acc-uuid-1"
        );
        when(accountService.debit(any(DebitAccountRequest.class))).thenReturn(response);

        mockMvc.perform(post("/accounts/debit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.amount").value(300.0))
                .andExpect(jsonPath("$.type").value("DEBIT"))
                .andExpect(jsonPath("$.accountId").value("acc-uuid-1"));
    }

    @Test
    void debitShouldReturn400WhenBalanceIsInsufficient() throws Exception {
        DebitAccountRequest request = new DebitAccountRequest("acc-uuid-1", 10_000.0);
        when(accountService.debit(any(DebitAccountRequest.class)))
                .thenThrow(new InsufficientBalanceException("INSUFFICIENT_BALANCE"));

        mockMvc.perform(post("/accounts/debit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.messages", hasItem("INSUFFICIENT_BALANCE")));
    }
}
