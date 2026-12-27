package io.github.gabrielcunha.orderevents.events;

import io.github.gabrielcunha.orderevents.config.KafkaTopicsConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;


@Slf4j
@RequiredArgsConstructor
@Component
public class OrderEventPublisher {

    private final KafkaTemplate<String, OrderCreated> kafka;

    public void publish(OrderCreated event) {
        kafka.send(KafkaTopicsConfig.ORDERS_V1, event.orderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("failed to publish {}", event, ex);
                    } else {
                        log.info("published eventId={} orderId={} partition={} offset={}",
                                event.eventId(), event.orderId(),
                                result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                    }
                });
    }
}
