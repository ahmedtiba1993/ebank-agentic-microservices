package com.tiba.accountservice.mapper;

import com.tiba.accountservice.domain.AccountTransaction;
import com.tiba.accountservice.dto.AccountTransactionResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccountTransactionMapper {

    @Mapping(target = "accountId", source = "account.id")
    AccountTransactionResponse toAccountTransactionResponse(AccountTransaction transaction);
}
