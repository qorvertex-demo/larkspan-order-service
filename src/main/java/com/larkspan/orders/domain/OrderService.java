package com.larkspan.orders.domain;

import com.larkspan.orders.events.OrderEventPublisher;
import com.larkspan.orders.events.OrderPlacedEvent;
import com.larkspan.orders.payments.PaymentClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    static final Set<String> CHANNELS = Set.of("web", "partner", "store");
    static final int MAX_LINES = 50;

    private final OrderPlacement placement;
    private final OrderRepository orders;
    private final OrderEventPublisher events;
    private final PaymentClient payments;

    public OrderService(OrderPlacement placement, OrderRepository orders,
                        OrderEventPublisher events, PaymentClient payments) {
        this.placement = placement;
        this.orders = orders;
        this.events = events;
        this.payments = payments;
    }

    public static class InvalidOrderException extends RuntimeException {
        public InvalidOrderException(String message) {
            super(message);
        }
    }

    /**
     * Places an order, announces it on order.placed and asks for payment. If the
     * payment request fails the order stands, still PLACED, and is retried by the
     * payments reconciliation job; the customer is not charged twice.
     */
    @Transactional
    public Order place(String customerRef, String channel, List<OrderPlacement.Line> lines) {
        if (!CHANNELS.contains(channel)) {
            throw new InvalidOrderException("unknown channel " + channel);
        }
        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            throw new InvalidOrderException("an order has between 1 and " + MAX_LINES + " lines");
        }
        OrderPlacement.Placed placed = placement.place(customerRef, channel, lines);
        Order order = orders.findById(placed.orderId())
                .orElseThrow(() -> new IllegalStateException("place_order returned " + placed.orderId() + " but no row"));

        events.orderPlaced(new OrderPlacedEvent(
                placed.orderId(), order.getOrderNumber(), order.getCustomerRef(), order.getChannel(),
                order.getTotalCents(), order.getCurrency(), order.getPlacedAt(),
                lines.stream().map(l -> new OrderPlacedEvent.Line(l.sku(), l.quantity())).toList()));

        try {
            payments.requestPayment(new PaymentClient.PaymentRequest(
                    order.getOrderNumber(), order.getCustomerRef(), order.getTotalCents(), order.getCurrency()));
        } catch (RuntimeException e) {
            log.warn("payment request for {} failed; reconciliation will retry", order.getOrderNumber(), e);
        }
        return order;
    }

    @Transactional(readOnly = true)
    public Optional<Order> find(String orderNumber) {
        return orders.findByOrderNumber(orderNumber);
    }

    @Transactional(readOnly = true)
    public List<Order> recentFor(String customerRef) {
        return orders.findTop20ByCustomerRefOrderByPlacedAtDesc(customerRef);
    }

    @Transactional
    public boolean markPaid(String orderNumber) {
        return orders.findByOrderNumber(orderNumber).map(Order::markPaid).orElse(false);
    }

    @Transactional
    public boolean cancel(String orderNumber) {
        return orders.findByOrderNumber(orderNumber).map(Order::cancel).orElse(false);
    }
}
