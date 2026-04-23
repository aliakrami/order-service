package ir.aliakrami.orderservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderProcessedEvent {
    private String eventId;
    private String orderId;
    private String status;
    private String message;

    @Builder.Default
    private Instant occurredAt = Instant.now();
}
