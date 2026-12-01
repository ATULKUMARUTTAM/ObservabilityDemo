package com.example.orderservice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class PaymentClient {
    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);

    private final RestClient restClient;

    public PaymentClient(RestClient.Builder builder,
                         @Value("${services.payment.url}") String paymentUrl) {
        this.restClient = builder.baseUrl(paymentUrl).build();
    }

    public PaymentResponse processPayment(OrderRequest order) {
        try {
            return restClient.post()
                    .uri("/payments")
                    .body(order)
                    .retrieve()
                    .body(PaymentResponse.class);
        } catch (RestClientResponseException exception) {
            log.error("Payment service rejected order with HTTP status {}: {}",
                    exception.getStatusCode().value(), exception.getResponseBodyAsString());
            throw new PaymentFailedException("Payment service returned HTTP "
                    + exception.getStatusCode().value(), exception);
        } catch (RuntimeException exception) {
            log.error("Could not reach payment service", exception);
            throw new PaymentFailedException("Payment service is unavailable", exception);
        }
    }

    public static class PaymentFailedException extends RuntimeException {
        public PaymentFailedException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
