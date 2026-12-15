package com.tiba.accountservice.service;

import com.tiba.accountservice.domain.Account;
import com.tiba.accountservice.domain.AccountStatus;
import com.tiba.accountservice.domain.AccountTransaction;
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
import com.tiba.accountservice.mapper.AccountMapper;
import com.tiba.accountservice.mapper.AccountTransactionMapper;
import com.tiba.accountservice.repository.AccountRepository;
import com.tiba.accountservice.repository.AccountTransactionRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountTransactionRepository accountTransactionRepository;

    @Spy
    private AccountMapper accountMapper = Mappers.getMapper(AccountMapper.class);

    @Spy
    private AccountTransactionMapper accountTransactionMapper = Mappers.getMapper(AccountTransactionMapper.class);

    @InjectMocks
    private AccountService accountService;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void saveNewAccountShouldPersistAccountAndReturnGeneratedId() {
        CreateAccountRequest request = new CreateAccountRequest(
                2500.50,
                AccountType.SAVING_ACCOUNT,
                " MAD ",
                10L
        );

        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
            Account toSave = invocation.getArgument(0);
            toSave.setId("acc-uuid-123");
            return toSave;
        });

        String accountId = accountService.saveNewAccount(request);

        assertThat(accountId).isEqualTo("acc-uuid-123");

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(accountCaptor.capture());

        Account captured = accountCaptor.getValue();
        assertThat(captured.getBalance()).isEqualTo(2500.50);
        assertThat(captured.getType()).isEqualTo(AccountType.SAVING_ACCOUNT);
        assertThat(captured.getCurrency()).isEqualTo("MAD");
        assertThat(captured.getCustomerId()).isEqualTo(10L);
        assertThat(captured.getStatus()).isEqualTo(AccountStatus.CREATED);
        assertThat(captured.getCreatedAt()).isNotNull();

        ArgumentCaptor<AccountTransaction> transactionCaptor = ArgumentCaptor.forClass(AccountTransaction.class);
        verify(accountTransactionRepository).save(transactionCaptor.capture());

        AccountTransaction capturedTransaction = transactionCaptor.getValue();
        assertThat(capturedTransaction.getAmount()).isEqualTo(2500.50);
        assertThat(capturedTransaction.getType()).isEqualTo(TransactionType.CREDIT);
        assertThat(capturedTransaction.getDateTime()).isNotNull();
        assertThat(capturedTransaction.getAccount()).isSameAs(captured);
    }

    @Test
    void createAccountRequestShouldFailValidationWhenFieldsAreInvalid() {
        CreateAccountRequest invalidRequest = new CreateAccountRequest(
                -10.0,
                null,
                "   ",
                null
        );

        Set<ConstraintViolation<CreateAccountRequest>> violations = validator.validate(invalidRequest);

        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder(
                        "INITIAL_BALANCE_MUST_BE_ZERO_OR_POSITIVE",
                        "ACCOUNT_TYPE_IS_REQUIRED",
                        "CURRENCY_IS_REQUIRED",
                        "CUSTOMER_ID_IS_REQUIRED"
                );
    }

    @Test
    void getAccountByIdShouldReturnAccountResponseWhenFound() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 14, 23, 5);
        Account account = Account.builder()
                .id("acc-uuid-999")
                .createdAt(createdAt)
                .balance(1200.0)
                .type(AccountType.CURRENT_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("EUR")
                .customerId(5L)
                .build();

        when(accountRepository.findById("acc-uuid-999")).thenReturn(Optional.of(account));

        AccountResponse response = accountService.getAccountById("acc-uuid-999");

        assertThat(response.id()).isEqualTo("acc-uuid-999");
        assertThat(response.createdAt()).isEqualTo(createdAt);
        assertThat(response.balance()).isEqualTo(1200.0);
        assertThat(response.type()).isEqualTo(AccountType.CURRENT_ACCOUNT);
        assertThat(response.status()).isEqualTo(AccountStatus.CREATED);
        assertThat(response.currency()).isEqualTo("EUR");
        assertThat(response.customerId()).isEqualTo(5L);
    }

    @Test
    void getAccountByIdShouldThrowAccountNotFoundExceptionWhenMissing() {
        when(accountRepository.findById("unknown-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById("unknown-id"))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessage("ACCOUNT_NOT_FOUND");
    }

    @Test
    void creditShouldUpdateBalanceAndPersistCreditTransaction() {
        Account account = Account.builder()
                .id("acc-uuid-100")
                .balance(1000.0)
                .type(AccountType.CURRENT_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("MAD")
                .customerId(3L)
                .build();

        when(accountRepository.findById("acc-uuid-100")).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountTransactionRepository.save(any(AccountTransaction.class))).thenAnswer(invocation -> {
            AccountTransaction tx = invocation.getArgument(0);
            tx.setId(99L);
            return tx;
        });

        AccountTransactionResponse response = accountService.credit(new CreditAccountRequest(" acc-uuid-100 ", 500.0));

        assertThat(account.getBalance()).isEqualTo(1500.0);
        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.amount()).isEqualTo(500.0);
        assertThat(response.type()).isEqualTo(TransactionType.CREDIT);
        assertThat(response.dateTime()).isNotNull();
        assertThat(response.accountId()).isEqualTo("acc-uuid-100");

        verify(accountRepository).save(account);
        verify(accountTransactionRepository).save(any(AccountTransaction.class));
    }

    @Test
    void creditShouldThrowAccountNotFoundExceptionWhenAccountMissing() {
        when(accountRepository.findById("missing-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.credit(new CreditAccountRequest("missing-id", 100.0)))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessage("ACCOUNT_NOT_FOUND");

        verify(accountTransactionRepository, never()).save(any());
    }

    @Test
    void creditShouldThrowAccountBlockedExceptionWhenAccountIsBlocked() {
        Account blockedAccount = Account.builder()
                .id("acc-blocked")
                .balance(1000.0)
                .status(AccountStatus.BLOCKED)
                .build();

        when(accountRepository.findById("acc-blocked")).thenReturn(Optional.of(blockedAccount));

        assertThatThrownBy(() -> accountService.credit(new CreditAccountRequest("acc-blocked", 100.0)))
                .isInstanceOf(AccountBlockedException.class)
                .hasMessage("ACCOUNT_IS_BLOCKED");

        assertThat(blockedAccount.getBalance()).isEqualTo(1000.0);
        verify(accountRepository, never()).save(any());
        verify(accountTransactionRepository, never()).save(any());
    }

    @Test
    void creditAccountRequestShouldFailValidationWhenFieldsAreInvalid() {
        CreditAccountRequest zeroAmountRequest = new CreditAccountRequest("   ", 0.0);
        CreditAccountRequest negativeAmountRequest = new CreditAccountRequest("acc-1", -50.0);

        Set<ConstraintViolation<CreditAccountRequest>> zeroViolations = validator.validate(zeroAmountRequest);
        Set<ConstraintViolation<CreditAccountRequest>> negativeViolations = validator.validate(negativeAmountRequest);

        assertThat(zeroViolations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder(
                        "ACCOUNT_ID_IS_REQUIRED",
                        "AMOUNT_MUST_BE_POSITIVE"
                );
        assertThat(negativeViolations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactly("AMOUNT_MUST_BE_POSITIVE");
    }

    @Test
    void debitShouldUpdateBalanceAndPersistDebitTransaction() {
        Account account = Account.builder()
                .id("acc-uuid-200")
                .balance(1000.0)
                .type(AccountType.CURRENT_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("MAD")
                .customerId(3L)
                .build();

        when(accountRepository.findById("acc-uuid-200")).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountTransactionRepository.save(any(AccountTransaction.class))).thenAnswer(invocation -> {
            AccountTransaction tx = invocation.getArgument(0);
            tx.setId(101L);
            return tx;
        });

        AccountTransactionResponse response = accountService.debit(new DebitAccountRequest(" acc-uuid-200 ", 400.0));

        assertThat(account.getBalance()).isEqualTo(600.0);
        assertThat(response.id()).isEqualTo(101L);
        assertThat(response.amount()).isEqualTo(400.0);
        assertThat(response.type()).isEqualTo(TransactionType.DEBIT);
        assertThat(response.dateTime()).isNotNull();
        assertThat(response.accountId()).isEqualTo("acc-uuid-200");

        verify(accountRepository).save(account);
        verify(accountTransactionRepository).save(any(AccountTransaction.class));
    }

    @Test
    void debitShouldThrowAccountNotFoundExceptionWhenAccountMissing() {
        when(accountRepository.findById("missing-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.debit(new DebitAccountRequest("missing-id", 100.0)))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessage("ACCOUNT_NOT_FOUND");

        verify(accountTransactionRepository, never()).save(any());
    }

    @Test
    void debitShouldThrowAccountBlockedExceptionWhenAccountIsBlocked() {
        Account blockedAccount = Account.builder()
                .id("acc-blocked")
                .balance(1000.0)
                .status(AccountStatus.BLOCKED)
                .build();

        when(accountRepository.findById("acc-blocked")).thenReturn(Optional.of(blockedAccount));

        assertThatThrownBy(() -> accountService.debit(new DebitAccountRequest("acc-blocked", 100.0)))
                .isInstanceOf(AccountBlockedException.class)
                .hasMessage("ACCOUNT_IS_BLOCKED");

        assertThat(blockedAccount.getBalance()).isEqualTo(1000.0);
        verify(accountRepository, never()).save(any());
        verify(accountTransactionRepository, never()).save(any());
    }

    @Test
    void debitShouldThrowInsufficientBalanceExceptionWhenBalanceIsTooLow() {
        Account account = Account.builder()
                .id("acc-low")
                .balance(150.0)
                .status(AccountStatus.CREATED)
                .build();

        when(accountRepository.findById("acc-low")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.debit(new DebitAccountRequest("acc-low", 200.0)))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("INSUFFICIENT_BALANCE");

        assertThat(account.getBalance()).isEqualTo(150.0);
        verify(accountRepository, never()).save(any());
        verify(accountTransactionRepository, never()).save(any());
    }

    @Test
    void debitAccountRequestShouldFailValidationWhenFieldsAreInvalid() {
        DebitAccountRequest zeroAmountRequest = new DebitAccountRequest("   ", 0.0);
        DebitAccountRequest negativeAmountRequest = new DebitAccountRequest("acc-1", -25.0);

        Set<ConstraintViolation<DebitAccountRequest>> zeroViolations = validator.validate(zeroAmountRequest);
        Set<ConstraintViolation<DebitAccountRequest>> negativeViolations = validator.validate(negativeAmountRequest);

        assertThat(zeroViolations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder(
                        "ACCOUNT_ID_IS_REQUIRED",
                        "AMOUNT_MUST_BE_POSITIVE"
                );
        assertThat(negativeViolations)
                .extracting(ConstraintViolation::getMessage)
                .containsExactly("AMOUNT_MUST_BE_POSITIVE");
    }

    @Test
    void getAccountsByCustomerIdShouldReturnMappedList() {
        Account acc1 = Account.builder()
                .id("acc-c1-1")
                .balance(1700.0)
                .type(AccountType.CURRENT_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("MAD")
                .customerId(1L)
                .build();
        Account acc2 = Account.builder()
                .id("acc-c1-2")
                .balance(5000.0)
                .type(AccountType.SAVING_ACCOUNT)
                .status(AccountStatus.CREATED)
                .currency("EUR")
                .customerId(1L)
                .build();

        when(accountRepository.findByCustomerId(1L)).thenReturn(List.of(acc1, acc2));

        List<AccountResponse> result = accountService.getAccountsByCustomerId(1L);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AccountResponse::id).containsExactly("acc-c1-1", "acc-c1-2");
        assertThat(result).extracting(AccountResponse::customerId).containsOnly(1L);
    }

    @Test
    void getAccountsByCustomerIdShouldReturnEmptyListWhenNoneFound() {
        when(accountRepository.findByCustomerId(999L)).thenReturn(List.of());

        List<AccountResponse> result = accountService.getAccountsByCustomerId(999L);

        assertThat(result).isEmpty();
    }
}
