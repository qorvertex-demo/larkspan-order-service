package com.larkspan.orders.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A row of commerce.orders. Rows are created by the place_order procedure, never
 * by inserting this entity, so prices always come from the catalogue.
 */
@Entity
@Table(name = "orders", schema = "commerce")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, updatable = false)
    private String orderNumber;

    @Column(name = "customer_ref", nullable = false, updatable = false)
    private String customerRef;

    @Column(name = "channel", nullable = false, updatable = false)
    private String channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    @Column(name = "total_cents", nullable = false, updatable = false)
    private int totalCents;

    @Column(name = "currency", nullable = false, updatable = false)
    private String currency;

    @Column(name = "placed_at", nullable = false, updatable = false)
    private OffsetDateTime placedAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("id.lineNo")
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
    }

    public Order(String orderNumber, String customerRef, String channel, int totalCents) {
        this.orderNumber = orderNumber;
        this.customerRef = customerRef;
        this.channel = channel;
        this.totalCents = totalCents;
        this.currency = "USD";
        this.status = OrderStatus.PLACED;
        this.placedAt = OffsetDateTime.now();
        this.updatedAt = this.placedAt;
    }

    /** PLACED → PAID only; a payment for a cancelled order is not applied. */
    public boolean markPaid() {
        if (status != OrderStatus.PLACED) {
            return false;
        }
        status = OrderStatus.PAID;
        updatedAt = OffsetDateTime.now();
        return true;
    }

    /** An order that has not shipped can be cancelled. */
    public boolean cancel() {
        if (status == OrderStatus.SHIPPED || status == OrderStatus.CANCELLED) {
            return false;
        }
        status = OrderStatus.CANCELLED;
        updatedAt = OffsetDateTime.now();
        return true;
    }

    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public String getCustomerRef() { return customerRef; }
    public String getChannel() { return channel; }
    public OrderStatus getStatus() { return status; }
    public int getTotalCents() { return totalCents; }
    public String getCurrency() { return currency; }
    public OffsetDateTime getPlacedAt() { return placedAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public List<OrderLine> getLines() { return lines; }
}
