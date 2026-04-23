package ir.aliakrami.orderservice.consumer;

import ir.aliakrami.orderservice.event.OrderProcessedEvent;
import ir.aliakrami.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final OrderService orderService;

    @KafkaListener(
            topics = "${kafka.topics.order-processed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderProcessed(
            @Payload OrderProcessedEvent event,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received OrderProcessedEvent for orderId={} from partition={} offset={}",
                event.getOrderId(), partition, offset);

        try {
            orderService.handleOrderProcessed(event);
        } catch (Exception e) {
            log.error("Error handling OrderProcessedEvent for orderId={}: {}",
                    event.getOrderId(), e.getMessage(), e);
            // In production: route to a dead-letter topic or apply retry policy
        }
    }
}
