package com.larkspan.orders.payments;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Asks payment-service to take payment for an order. */
@Component
public class PaymentClient {

    private final RestClient http;

    public PaymentClient(RestClient.Builder builder, @Value("${larkspan.payment.base-url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    public record PaymentRequest(String orderNumber, String customerRef, int amountCents, String currency) {
    }

    public record PaymentResponse(String paymentId, String status) {
    }

    /**
     * Requests payment. payment-service answers at once with the payment it
     * created; the outcome arrives later on the RabbitMQ queue payment.completed.
     */
    public PaymentResponse requestPayment(PaymentRequest request) {
        return http.post()
                .uri("/v1/payments")
                .body(request)
                .retrieve()
                .body(PaymentResponse.class);
    }
}
