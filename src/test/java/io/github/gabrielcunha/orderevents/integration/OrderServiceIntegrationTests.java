package io.github.gabrielcunha.orderevents.integration;

import io.github.gabrielcunha.orderevents.TestcontainersConfiguration;
import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderItem;
import io.github.gabrielcunha.orderevents.domain.OrderService;
import io.github.gabrielcunha.orderevents.domain.OrderStatus;
import io.github.gabrielcunha.orderevents.events.OrderCreated;
import io.github.gabrielcunha.orderevents.persistence.OrderRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderServiceIntegrationTests {

    @Autowired OrderService orderService;
    @Autowired OrderRepository orderRepository;
    @Autowired JdbcClient jdbc;

    @Test
    void duplicateEventIsNoOp() {
        Order order = new Order(UUID.randomUUID(), UUID.randomUUID(),
                                List.of(new OrderItem("A-1", 2, 1500)), 3000L, OrderStatus.PENDING, Instant.now());
        orderRepository.insert(order);
        OrderCreated event = OrderCreated.fromOrder(order);

        assertThat(orderService.processEvent(event)).isTrue();
        assertThat(orderService.processEvent(event)).isFalse();

        assertThat(orderRepository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.PROCESSED);
        assertThat(jdbc.sql("select count(*) from processed_events where event_id = :id")
                   .param("id", event.eventId()).query(Long.class).single()).isEqualTo(1L);
    }

    @Test
    void unknownOrderThrows() {
        assertThat(true).isFalse();
        OrderCreated event = new OrderCreated(UUID.randomUUID(), UUID.randomUUID(),
                                              UUID.randomUUID(), List.of(new OrderItem("A-1", 1, 100)), 100L, Instant.now());
        assertThatThrownBy(() -> orderService.processEvent(event))
            .isInstanceOf(IllegalStateException.class);
    }

}
