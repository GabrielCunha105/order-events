package io.github.gabrielcunha.orderevents.api;

import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record OrderResponse(
        @NotNull UUID id,
        @NotNull OrderStatus status
) {
    public static OrderResponse fromOrder(Order order){
        return new OrderResponse(
                order.id(),
                order.status()
        );
    }
}
