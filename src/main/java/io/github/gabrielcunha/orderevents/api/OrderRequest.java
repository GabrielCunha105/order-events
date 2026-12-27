package io.github.gabrielcunha.orderevents.api;

import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderItem;
import io.github.gabrielcunha.orderevents.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderRequest(
        @NotNull UUID customerId,
        @Valid @NotEmpty List<OrderItem> items,
        @NotNull @Positive Long totalCents
) {
    public Order pending() {
        return new Order(UUID.randomUUID(), this.customerId(), this.items(),
                this.totalCents(), OrderStatus.PENDING, Instant.now());
    }
}
