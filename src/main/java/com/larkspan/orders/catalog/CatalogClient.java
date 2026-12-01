package com.larkspan.orders.catalog;

import com.larkspan.catalog.v1.CatalogServiceGrpc;
import com.larkspan.catalog.v1.GetProductRequest;
import com.larkspan.catalog.v1.Product;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

/** Product names for order views, from catalog-service over gRPC. */
@Component
public class CatalogClient {

    private final ManagedChannel channel;
    private final CatalogServiceGrpc.CatalogServiceBlockingStub catalog;

    public CatalogClient(@Value("${larkspan.catalog.target}") String target) {
        this.channel = ManagedChannelBuilder.forTarget(target).usePlaintext().build();
        this.catalog = CatalogServiceGrpc.newBlockingStub(channel);
    }

    public Optional<String> productName(String sku) {
        try {
            Product product = catalog
                    .withDeadlineAfter(500, TimeUnit.MILLISECONDS)
                    .getProduct(GetProductRequest.newBuilder().setSku(sku).build());
            return Optional.of(product.getName());
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                return Optional.empty();
            }
            // An order view without names is better than no order view.
            return Optional.empty();
        }
    }

    @PreDestroy
    void close() {
        channel.shutdown();
    }
}
