package com.api.SimplePayFlow.Records;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PaymentItemReq(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal unitPrice,
    @NotNull @Min(1) @Max(9999) Integer quantity
) {
}
