package io.github.gabrielcunha.orderevents.events;

import io.github.gabrielcunha.orderevents.config.KafkaTopicsConfig;
import io.github.gabrielcunha.orderevents.domain.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Slf4j
@Component
public class OrderEventConsumer {

    private final OrderService orderService;

    @KafkaListener(topics = KafkaTopicsConfig.ORDERS_V1)
    public void onMessage(OrderCreated orderCreated) {
        boolean transitioned = orderService.markProcessed(orderCreated.orderId());
        if (transitioned) {
            log.info("processed eventId={} orderId={}", orderCreated.eventId(), orderCreated.orderId());
        } else {
            log.info("no-op (already processed or unknown order) eventId={} orderId={}",
                    orderCreated.eventId(), orderCreated.orderId());
        }
    }
}
