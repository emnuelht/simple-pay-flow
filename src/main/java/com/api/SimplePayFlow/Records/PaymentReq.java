package com.api.SimplePayFlow.Records;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaymentReq(
    @Size(max = 255) String description,
    @Size(max = 100) String externalReference,
    @Valid CustomerReq customer,
    @NotEmpty @Size(max = 50) List<@NotNull @Valid PaymentItemReq> items
) {
}
