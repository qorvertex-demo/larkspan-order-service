package com.larkspan.orders.events;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publishes order events to Kafka, keyed by order number. */
@Component
public class OrderEventPublisher {

    public static final String ORDER_PLACED = "order.placed";

    private final KafkaTemplate<String, Object> kafka;

    public OrderEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void orderPlaced(OrderPlacedEvent event) {
        kafka.send("order.placed", event.orderNumber(), event);
    }
}
