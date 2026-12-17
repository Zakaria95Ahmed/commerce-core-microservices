package com.ecommerce.sharedkernel.money;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * External API representation of Money using decimal strings (never floating-point).
 */
public record MoneyDto(
        @NotBlank(message = "Amount is required")
        @Pattern(regexp = "^-?\\d+(\\.\\d{1,4})?$", message = "Amount must be a valid decimal string")
        String amount,

        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 3, message = "Currency code must be 3 ISO 4217 letters")
        String currency
) {
}