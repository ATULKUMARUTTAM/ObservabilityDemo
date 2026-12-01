package com.example.orderservice;

public record OrderResponse(String orderId, String product, int quantity,
                            String status, String paymentStatus) {
}
