package com.example.paymentservice;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record PaymentRequest(
        @NotBlank(message = "product is required") String product,
        @Min(value = 1, message = "quantity must be at least 1") int quantity) {
}
