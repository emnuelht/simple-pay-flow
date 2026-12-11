package com.api.SimplePayFlow.Records;

import jakarta.validation.constraints.NotBlank;

public record PayReq(
    @NotBlank String copyPaste
) {
}