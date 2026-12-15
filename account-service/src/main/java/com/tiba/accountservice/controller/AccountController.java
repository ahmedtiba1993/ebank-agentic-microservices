package com.tiba.accountservice.controller;

import com.tiba.accountservice.dto.AccountResponse;
import com.tiba.accountservice.dto.AccountTransactionResponse;
import com.tiba.accountservice.dto.CreateAccountRequest;
import com.tiba.accountservice.dto.CreditAccountRequest;
import com.tiba.accountservice.dto.DebitAccountRequest;
import com.tiba.accountservice.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/accounts")
@Validated
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<Map<String, String>> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        String id = accountService.saveNewAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(
            @PathVariable @NotBlank(message = "ACCOUNT_ID_IS_REQUIRED") String id
    ) {
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<AccountResponse>> getAccountsByCustomerId(
            @PathVariable @Positive(message = "CUSTOMER_ID_MUST_BE_POSITIVE") Long customerId
    ) {
        return ResponseEntity.ok(accountService.getAccountsByCustomerId(customerId));
    }

    @PostMapping("/credit")
    public ResponseEntity<AccountTransactionResponse> credit(@Valid @RequestBody CreditAccountRequest request) {
        return ResponseEntity.ok(accountService.credit(request));
    }

    @PostMapping("/debit")
    public ResponseEntity<AccountTransactionResponse> debit(@Valid @RequestBody DebitAccountRequest request) {
        return ResponseEntity.ok(accountService.debit(request));
    }
}
