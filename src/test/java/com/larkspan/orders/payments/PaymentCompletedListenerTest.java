package com.larkspan.orders.payments;

import com.larkspan.orders.domain.OrderService;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PaymentCompletedListenerTest {

    private final OrderService orders = mock(OrderService.class);
    private final PaymentCompletedListener listener = new PaymentCompletedListener(orders);

    @Test
    void aCapturedPaymentMarksTheOrderPaid() {
        listener.onPaymentCompleted(new PaymentCompletedListener.PaymentCompleted("pay_1", "LK-00100001", "CAPTURED", 38900));
        verify(orders).markPaid("LK-00100001");
    }

    @Test
    void aDeclinedPaymentLeavesTheOrderAlone() {
        listener.onPaymentCompleted(new PaymentCompletedListener.PaymentCompleted("pay_2", "LK-00100002", "DECLINED", 5495));
        verify(orders, never()).markPaid(anyString());
    }
}
