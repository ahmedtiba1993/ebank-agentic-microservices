package com.tiba.accountservice.service;

import com.tiba.accountservice.domain.Account;
import com.tiba.accountservice.domain.AccountStatus;
import com.tiba.accountservice.domain.AccountTransaction;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountTransactionRepository accountTransactionRepository;
    private final AccountMapper accountMapper;
    private final AccountTransactionMapper accountTransactionMapper;

    @Transactional
    public String saveNewAccount(CreateAccountRequest request) {
        Account account = accountMapper.toAccount(request);
        account.setCreatedAt(LocalDateTime.now());
        account.setStatus(AccountStatus.CREATED);

        Account savedAccount = accountRepository.save(account);
        recordTransaction(savedAccount, savedAccount.getBalance(), TransactionType.CREDIT);

        return savedAccount.getId();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(String id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("ACCOUNT_NOT_FOUND"));
        return accountMapper.toAccountResponse(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByCustomerId(Long customerId) {
        List<Account> accounts = accountRepository.findByCustomerId(customerId);
        return accountMapper.toAccountResponseList(accounts);
    }

    @Transactional
    public AccountTransactionResponse credit(CreditAccountRequest request) {
        Account account = findOperableAccount(request.accountId());

        account.setBalance(account.getBalance() + request.amount());
        Account savedAccount = accountRepository.save(account);

        AccountTransaction savedTransaction = recordTransaction(savedAccount, request.amount(), TransactionType.CREDIT);
        return accountTransactionMapper.toAccountTransactionResponse(savedTransaction);
    }

    @Transactional
    public AccountTransactionResponse debit(DebitAccountRequest request) {
        Account account = findOperableAccount(request.accountId());

        if (account.getBalance() < request.amount()) {
            throw new InsufficientBalanceException("INSUFFICIENT_BALANCE");
        }

        account.setBalance(account.getBalance() - request.amount());
        Account savedAccount = accountRepository.save(account);

        AccountTransaction savedTransaction = recordTransaction(savedAccount, request.amount(), TransactionType.DEBIT);
        return accountTransactionMapper.toAccountTransactionResponse(savedTransaction);
    }

    private Account findOperableAccount(String accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("ACCOUNT_NOT_FOUND"));

        if (account.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException("ACCOUNT_IS_BLOCKED");
        }
        return account;
    }

    private AccountTransaction recordTransaction(Account account, double amount, TransactionType type) {
        AccountTransaction transaction = AccountTransaction.builder()
                .amount(amount)
                .type(type)
                .dateTime(LocalDateTime.now())
                .account(account)
                .build();
        return accountTransactionRepository.save(transaction);
    }
}
