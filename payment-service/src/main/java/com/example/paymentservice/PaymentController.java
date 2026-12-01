package com.example.paymentservice;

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
@RequestMapping("/payments")
public class PaymentController {
    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    @PostMapping
    public PaymentResponse processPayment(@Valid @RequestBody PaymentRequest request) {
        log.info("Starting payment for product {} with quantity {}",
                request.product(), request.quantity());
        pauseForDemo();

        if ("FAIL".equalsIgnoreCase(request.product())) {
            log.error("Payment declined for reserved demo product {}", request.product());
            throw new PaymentDeclinedException("Payment declined for product FAIL");
        }

        String paymentId = UUID.randomUUID().toString();
        log.info("Payment {} completed successfully", paymentId);
        return new PaymentResponse(paymentId, "APPROVED", "Payment successful");
    }

    @ExceptionHandler(PaymentDeclinedException.class)
    public ResponseEntity<PaymentError> declined(PaymentDeclinedException exception) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new PaymentError("PAYMENT_DECLINED", exception.getMessage()));
    }

    private void pauseForDemo() {
        try {
            Thread.sleep(1_000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Payment processing was interrupted", exception);
        }
    }

    public record PaymentError(String code, String message) {
    }

    public static class PaymentDeclinedException extends RuntimeException {
        public PaymentDeclinedException(String message) {
            super(message);
        }
    }
}
