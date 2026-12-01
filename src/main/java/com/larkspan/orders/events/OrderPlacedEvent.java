package com.larkspan.orders.events;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * The order.placed message. inventory-service reserves stock from it. The
 * order-events-bridge publishes the same shape for orders taken by the legacy
 * ERP, with channel "legacy".
 */
public record OrderPlacedEvent(
        long orderId,
        String orderNumber,
        String customerRef,
        String channel,
        int totalCents,
        String currency,
        OffsetDateTime placedAt,
        List<Line> lines) {

    public record Line(String sku, int quantity) {
    }
}
