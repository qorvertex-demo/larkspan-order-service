package com.larkspan.orders.payments;

import com.larkspan.orders.domain.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Marks an order PAID when payment-service reports a captured payment. */
@Component
public class PaymentCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentCompletedListener.class);

    private final OrderService orders;

    public PaymentCompletedListener(OrderService orders) {
        this.orders = orders;
    }

    public record PaymentCompleted(String paymentId, String orderNumber, String status, int amountCents) {
    }

    @RabbitListener(queues = "payment.completed")
    public void onPaymentCompleted(PaymentCompleted message) {
        if (!"CAPTURED".equals(message.status())) {
            log.info("payment {} for {} ended {}; order left as is",
                    message.paymentId(), message.orderNumber(), message.status());
            return;
        }
        if (!orders.markPaid(message.orderNumber())) {
            log.warn("payment {} captured for {}, which is not awaiting payment",
                    message.paymentId(), message.orderNumber());
        }
    }
}
