package com.tiba.accountservice.mapper;

import com.tiba.accountservice.domain.Account;
import com.tiba.accountservice.dto.AccountResponse;
import com.tiba.accountservice.dto.CreateAccountRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AccountMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "status", ignore = true)
    Account toAccount(CreateAccountRequest request);

    AccountResponse toAccountResponse(Account account);

    List<AccountResponse> toAccountResponseList(List<Account> accounts);
}
