package com.larkspan.orders.domain;

import com.larkspan.orders.events.OrderEventPublisher;
import com.larkspan.orders.events.OrderPlacedEvent;
import com.larkspan.orders.payments.PaymentClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private final OrderPlacement placement = mock(OrderPlacement.class);
    private final OrderRepository repository = mock(OrderRepository.class);
    private final OrderEventPublisher events = mock(OrderEventPublisher.class);
    private final PaymentClient payments = mock(PaymentClient.class);
    private final OrderService service = new OrderService(placement, repository, events, payments);

    private final List<OrderPlacement.Line> lines = List.of(new OrderPlacement.Line("TNT-2P-ULTRA", 1));
    private Order placed;

    @BeforeEach
    void setUp() {
        placed = new Order("LK-00100001", "C-100245", "web", 38900);
        when(placement.place(anyString(), anyString(), anyList()))
                .thenReturn(new OrderPlacement.Placed(1L, "LK-00100001"));
        when(repository.findById(1L)).thenReturn(Optional.of(placed));
    }

    @Test
    void placingAnOrderAnnouncesItAndRequestsPayment() {
        Order order = service.place("C-100245", "web", lines);

        ArgumentCaptor<OrderPlacedEvent> event = ArgumentCaptor.forClass(OrderPlacedEvent.class);
        verify(events).orderPlaced(event.capture());
        assertThat(event.getValue().orderNumber()).isEqualTo("LK-00100001");
        assertThat(event.getValue().lines()).containsExactly(new OrderPlacedEvent.Line("TNT-2P-ULTRA", 1));

        ArgumentCaptor<PaymentClient.PaymentRequest> payment = ArgumentCaptor.forClass(PaymentClient.PaymentRequest.class);
        verify(payments).requestPayment(payment.capture());
        assertThat(payment.getValue().amountCents()).isEqualTo(38900);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
    }

    @Test
    void aFailedPaymentRequestDoesNotLoseTheOrder() {
        when(payments.requestPayment(any())).thenThrow(new IllegalStateException("payment-service down"));

        Order order = service.place("C-100245", "web", lines);

        assertThat(order.getOrderNumber()).isEqualTo("LK-00100001");
        verify(events).orderPlaced(any());
    }

    @Test
    void anUnknownChannelIsRefusedBeforeAnythingIsWritten() {
        assertThatThrownBy(() -> service.place("C-100245", "fax", lines))
                .isInstanceOf(OrderService.InvalidOrderException.class);
        verify(placement, never()).place(anyString(), anyString(), anyList());
    }

    @Test
    void anOrderWithNoLinesIsRefused() {
        assertThatThrownBy(() -> service.place("C-100245", "web", List.of()))
                .isInstanceOf(OrderService.InvalidOrderException.class);
    }

    @Test
    void markPaidOnlyMovesAPlacedOrder() {
        when(repository.findByOrderNumber("LK-00100001")).thenReturn(Optional.of(placed));
        assertThat(service.markPaid("LK-00100001")).isTrue();
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(service.markPaid("LK-00100001")).as("a second capture is not applied").isFalse();
    }

    @Test
    void aCancelledOrderIsNotMarkedPaid() {
        when(repository.findByOrderNumber("LK-00100001")).thenReturn(Optional.of(placed));
        assertThat(service.cancel("LK-00100001")).isTrue();
        assertThat(service.markPaid("LK-00100001")).isFalse();
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }
}
