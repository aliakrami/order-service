package ir.aliakrami.orderservice;

import ir.aliakrami.orderservice.dto.CreateOrderRequest;
import ir.aliakrami.orderservice.dto.OrderResponse;
import ir.aliakrami.orderservice.event.OrderProcessedEvent;
import ir.aliakrami.orderservice.model.Order;
import ir.aliakrami.orderservice.producer.OrderEventProducer;
import ir.aliakrami.orderservice.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderEventProducer eventProducer;

    @InjectMocks
    private OrderService orderService;

    private CreateOrderRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new CreateOrderRequest();
        validRequest.setCustomerId("customer-123");
        validRequest.setProductId("product-456");
        validRequest.setQuantity(2);
        validRequest.setTotalAmount(new BigDecimal("99.99"));
    }

    @Test
    void createOrder_shouldReturnOrderResponse_andPublishEvent() {
        OrderResponse response = orderService.createOrder(validRequest);

        assertThat(response.getOrderId()).isNotNull();
        assertThat(response.getCustomerId()).isEqualTo("customer-123");
        assertThat(response.getStatus()).isEqualTo(Order.OrderStatus.PENDING);

        verify(eventProducer, times(1)).publishOrderCreated(any());
    }

    @Test
    void getOrder_shouldReturnOrder_whenExists() {
        OrderResponse created = orderService.createOrder(validRequest);
        OrderResponse fetched = orderService.getOrder(created.getOrderId());

        assertThat(fetched.getOrderId()).isEqualTo(created.getOrderId());
    }

    @Test
    void getOrder_shouldThrow_whenNotFound() {
        assertThatThrownBy(() -> orderService.getOrder(UUID.randomUUID().toString()))
                .isInstanceOf(OrderService.OrderNotFoundException.class);
    }

    @Test
    void handleOrderProcessed_shouldUpdateOrderStatus() {
        OrderResponse created = orderService.createOrder(validRequest);

        OrderProcessedEvent event = OrderProcessedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .orderId(created.getOrderId())
                .status("CONFIRMED")
                .message("Payment verified")
                .build();

        orderService.handleOrderProcessed(event);

        OrderResponse updated = orderService.getOrder(created.getOrderId());
        assertThat(updated.getStatus()).isEqualTo(Order.OrderStatus.CONFIRMED);
    }
}
