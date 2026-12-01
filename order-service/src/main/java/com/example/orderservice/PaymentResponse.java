package com.example.orderservice;

public record PaymentResponse(String paymentId, String status, String message) {
}
