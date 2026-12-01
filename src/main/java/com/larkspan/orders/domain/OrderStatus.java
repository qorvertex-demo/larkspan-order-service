package com.larkspan.orders.domain;

/** The values commerce.orders.status allows (see commerce-db V1). */
public enum OrderStatus {
    PLACED,
    PAID,
    SHIPPED,
    CANCELLED
}
