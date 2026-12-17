package com.ecommerce.sharedkernel.money;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface MoneyMapper {

    @Mapping(target = "amount", expression = "java(money.toDecimalString())")
    @Mapping(target = "currency", source = "currencyCode")
    MoneyDto toDto(Money money);

    default Money toDomain(MoneyDto dto) {
        if (dto == null) {
            return null;
        }
        return Money.of(dto.amount(), dto.currency());
    }
}