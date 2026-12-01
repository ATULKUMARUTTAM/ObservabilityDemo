package com.example.orderservice;

import jakarta.validation.Valid;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final PaymentClient paymentClient;

    public OrderController(PaymentClient paymentClient) {
        this.paymentClient = paymentClient;
    }

    @PostMapping
    public OrderResponse placeOrder(@Valid @RequestBody OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        log.info("Received order {} for product {} with quantity {}",
                orderId, request.product(), request.quantity());

        PaymentResponse payment = paymentClient.processPayment(request);
        log.info("Order {} completed with payment status {}", orderId, payment.status());
        return new OrderResponse(orderId, request.product(), request.quantity(),
                "ACCEPTED", payment.status());
    }

    @ExceptionHandler(PaymentClient.PaymentFailedException.class)
    public ResponseEntity<ApiError> paymentFailed(PaymentClient.PaymentFailedException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError("PAYMENT_FAILED", exception.getMessage()));
    }

    public record ApiError(String code, String message) {
    }
}
