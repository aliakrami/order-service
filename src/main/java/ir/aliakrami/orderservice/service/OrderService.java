package ir.aliakrami.orderservice.service;

import ir.aliakrami.orderservice.dto.CreateOrderRequest;
import ir.aliakrami.orderservice.dto.OrderResponse;
import ir.aliakrami.orderservice.event.OrderCreatedEvent;
import ir.aliakrami.orderservice.event.OrderProcessedEvent;
import ir.aliakrami.orderservice.model.Order;
import ir.aliakrami.orderservice.producer.OrderEventProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderEventProducer eventProducer;

    // In-memory store for demonstration purposes.
    // Replace with a proper repository (JPA, MongoDB, etc.) in production.
    private final Map<String, Order> orderStore = new ConcurrentHashMap<>();

    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .totalAmount(request.getTotalAmount())
                .build();

        orderStore.put(order.getOrderId(), order);
        log.info("Order created with orderId={}", order.getOrderId());

        OrderCreatedEvent event = OrderCreatedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .orderId(order.getOrderId())
                .customerId(order.getCustomerId())
                .productId(order.getProductId())
                .quantity(order.getQuantity())
                .totalAmount(order.getTotalAmount())
                .build();

        eventProducer.publishOrderCreated(event);

        return OrderResponse.from(order);
    }

    public OrderResponse getOrder(String orderId) {
        Order order = orderStore.get(orderId);
        if (order == null) {
            throw new OrderNotFoundException("Order not found: " + orderId);
        }
        return OrderResponse.from(order);
    }

    public void handleOrderProcessed(OrderProcessedEvent event) {
        Order order = orderStore.get(event.getOrderId());
        if (order == null) {
            log.warn("Received OrderProcessedEvent for unknown orderId={}", event.getOrderId());
            return;
        }

        order.setStatus(Order.OrderStatus.valueOf(event.getStatus()));
        orderStore.put(order.getOrderId(), order);

        log.info("Order status updated: orderId={} status={}", order.getOrderId(), order.getStatus());
    }

    public static class OrderNotFoundException extends RuntimeException {
        public OrderNotFoundException(String message) {
            super(message);
        }
    }
}
