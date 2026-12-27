package io.github.gabrielcunha.orderevents.events;

import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderItem;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreated(
        @NotNull UUID eventId,
        @NotNull UUID orderId,
        @NotNull UUID customerId,
        @NotEmpty List<OrderItem> items,
        @NotNull @Positive Long totalCents,
        @NotNull Instant occurredAt
) {
    public static OrderCreated fromOrder(Order order) {
        return new OrderCreated(
                UUID.randomUUID(),
                order.id(),
                order.customerId(),
                order.items(),
                order.totalCents(),
                order.createdAt()
        );
    }
}
