> **Part of the [QorVertex live demo](https://qorvertex.com).** A small sample application that shows one part of Larkspan Outfitters, a fictional retailer whose repositories span two generations of technology, coupled through shared databases, message queues and API contracts. It is intentionally minimal and not production code.

# order-service

> **Larkspan Outfitters is a fictional company.** This repository is sample code
> written for the QorVertex demo; the business, its people and its data are invented.

Order entry for the 2023 storefront, in Spring Boot. It takes orders through
`commerce.place_order` (owned by `commerce-db`), announces them on Kafka, asks
payment-service for payment, and marks orders paid when RabbitMQ says so.

| | |
|---|---|
| exposes | `POST /api/orders`, `GET /api/orders/{orderNumber}`, `GET /api/orders?customerRef=`, `POST /api/orders/{orderNumber}/cancel` |
| database | calls `commerce.place_order`; reads `commerce.orders`, `commerce.order_lines` (JPA); updates `orders.status` |
| publishes | Kafka `order.placed` (keyed by order number) |
| consumes | RabbitMQ queue `payment.completed` |
| calls | payment-service `POST /v1/payments`; catalog-service `CatalogService.GetProduct` (gRPC) |

Callers: storefront-bff and partner-portal.

## Order lifecycle

`PLACED` → `PAID` (payment captured) → `SHIPPED` (warehouse). Any order not yet
shipped can be `CANCELLED`; a payment captured for a cancelled order is not applied.

## Build and test

`catalog.proto` is compiled from the `contracts` repository, expected beside this
one (override with `-Dcontracts.dir=…`).

```bash
mvn test
docker build -f order-service/Dockerfile -t larkspan/order-service ..   # from this directory
```

## Configuration

`DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, `KAFKA_BROKERS`,
`RABBITMQ_HOST`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `PAYMENT_SERVICE_URL`,
`CATALOG_SERVICE_TARGET`.

## License

MIT
