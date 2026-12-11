package com.api.SimplePayFlow.Records;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerReq(
    @NotBlank @Size(max = 100) String name,
    @Email @Size(max = 150) String email,
    @Pattern(regexp = "\\d{11}", message = "deve ter 11 dígitos, somente números") String cpf
) {
}
