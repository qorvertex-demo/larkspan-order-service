package com.larkspan.orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/** A row of commerce.order_lines. */
@Entity
@Table(name = "order_lines", schema = "commerce")
public class OrderLine {

    @EmbeddedId
    private Id id;

    @MapsId("orderId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(name = "sku", nullable = false)
    private String sku;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_price_cents", nullable = false)
    private int unitPriceCents;

    protected OrderLine() {
    }

    public OrderLine(Order order, short lineNo, String sku, int quantity, int unitPriceCents) {
        this.id = new Id(order.getId(), lineNo);
        this.order = order;
        this.sku = sku;
        this.quantity = quantity;
        this.unitPriceCents = unitPriceCents;
    }

    public short getLineNo() { return id.lineNo; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public int getUnitPriceCents() { return unitPriceCents; }

    @Embeddable
    public static class Id implements Serializable {
        @Column(name = "order_id")
        private Long orderId;

        @Column(name = "line_no")
        private short lineNo;

        protected Id() {
        }

        public Id(Long orderId, short lineNo) {
            this.orderId = orderId;
            this.lineNo = lineNo;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Id other && Objects.equals(orderId, other.orderId) && lineNo == other.lineNo;
        }

        @Override
        public int hashCode() {
            return Objects.hash(orderId, lineNo);
        }
    }
}
