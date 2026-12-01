package com.larkspan.orders.api;

import com.larkspan.orders.catalog.CatalogClient;
import com.larkspan.orders.domain.Order;
import com.larkspan.orders.domain.OrderPlacement;
import com.larkspan.orders.domain.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;
    private final CatalogClient catalog;

    public OrderController(OrderService orders, CatalogClient catalog) {
        this.orders = orders;
        this.catalog = catalog;
    }

    public record LineRequest(@NotBlank String sku, @Min(1) int quantity) {
    }

    public record PlaceOrderRequest(@NotBlank String customerRef, @NotBlank String channel,
                                    @NotEmpty List<@Valid LineRequest> lines) {
    }

    public record LineView(short lineNo, String sku, String productName, int quantity, int unitPriceCents) {
    }

    public record OrderView(String orderNumber, String customerRef, String status, int totalCents,
                            String currency, OffsetDateTime placedAt, List<LineView> lines) {
    }

    @PostMapping
    public ResponseEntity<OrderView> place(@Valid @RequestBody PlaceOrderRequest request) {
        Order order = orders.place(request.customerRef(), request.channel(),
                request.lines().stream().map(l -> new OrderPlacement.Line(l.sku(), l.quantity())).toList());
        return ResponseEntity.status(HttpStatus.CREATED).body(view(order));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderView> get(@PathVariable String orderNumber) {
        return orders.find(orderNumber).map(o -> ResponseEntity.ok(view(o)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<OrderView> forCustomer(@RequestParam String customerRef) {
        return orders.recentFor(customerRef).stream().map(this::view).toList();
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable String orderNumber) {
        return orders.cancel(orderNumber) ? ResponseEntity.noContent().build()
                : ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @ExceptionHandler(OrderService.InvalidOrderException.class)
    ResponseEntity<Map<String, String>> invalid(OrderService.InvalidOrderException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    private OrderView view(Order o) {
        List<LineView> lines = o.getLines().stream()
                .map(l -> new LineView(l.getLineNo(), l.getSku(), catalog.productName(l.getSku()).orElse(null),
                        l.getQuantity(), l.getUnitPriceCents()))
                .toList();
        return new OrderView(o.getOrderNumber(), o.getCustomerRef(), o.getStatus().name(),
                o.getTotalCents(), o.getCurrency(), o.getPlacedAt(), lines);
    }
}
