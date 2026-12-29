package io.github.gabrielcunha.orderevents.domain;

import io.github.gabrielcunha.orderevents.events.OrderCreated;
import io.github.gabrielcunha.orderevents.events.OrderEventPublisher;
import io.github.gabrielcunha.orderevents.persistence.OrderRepository;
import io.github.gabrielcunha.orderevents.persistence.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OrderEventPublisher orderEventPublisher;

    public void create(Order order) {
        orderRepository.insert(order);
        orderEventPublisher.publish(OrderCreated.fromOrder(order));
    }

    @Transactional
    public boolean processEvent(OrderCreated event) {
        orderRepository.findById(event.orderId())
                .orElseThrow(() -> new IllegalStateException("unknown order " + event.orderId()));

        if (!processedEventRepository.record(event.eventId())) {
            return false;
        }
        return orderRepository.markProcessed(event.orderId());
    }
}
