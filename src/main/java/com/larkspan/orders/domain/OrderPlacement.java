package com.larkspan.orders.domain;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.Types;
import java.util.List;

/**
 * Calls commerce.place_order, the only way an order enters the commerce schema.
 * The procedure prices the lines from commerce.products; this class only sends
 * SKUs and quantities.
 */
@Repository
public class OrderPlacement {

    private static final String PLACE_ORDER = "CALL commerce.place_order(?, ?, ?::jsonb, ?, ?)";

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public OrderPlacement(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public record Line(String sku, int quantity) {
    }

    public record Placed(long orderId, String orderNumber) {
    }

    public Placed place(String customerRef, String channel, List<Line> lines) {
        String linesJson = toJson(lines);
        return jdbc.execute(PLACE_ORDER, (CallableStatement call) -> {
            call.setString(1, customerRef);
            call.setString(2, channel);
            call.setString(3, linesJson);
            call.setNull(4, Types.BIGINT);
            call.setNull(5, Types.VARCHAR);
            call.registerOutParameter(4, Types.BIGINT);
            call.registerOutParameter(5, Types.VARCHAR);
            call.execute();
            return new Placed(call.getLong(4), call.getString(5));
        });
    }

    private String toJson(List<Line> lines) {
        try {
            return json.writeValueAsString(lines);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("order lines are not serialisable", e);
        }
    }
}
