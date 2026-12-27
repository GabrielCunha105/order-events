package io.github.gabrielcunha.orderevents.domain;

import io.github.gabrielcunha.orderevents.events.OrderCreated;
import io.github.gabrielcunha.orderevents.events.OrderEventPublisher;
import io.github.gabrielcunha.orderevents.persistence.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher orderEventPublisher;

    public void create(Order order) {
        orderRepository.insert(order);
        orderEventPublisher.publish(OrderCreated.fromOrder(order));
    }

    public boolean markProcessed(UUID orderId) {
        return orderRepository.markProcessed(orderId);
    }
}
