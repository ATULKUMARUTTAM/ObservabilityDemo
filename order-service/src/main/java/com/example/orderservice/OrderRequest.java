package com.example.orderservice;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record OrderRequest(
        @NotBlank(message = "product is required") String product,
        @Min(value = 1, message = "quantity must be at least 1") int quantity) {
}
