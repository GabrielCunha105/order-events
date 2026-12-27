package io.github.gabrielcunha.orderevents.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Order(UUID id, UUID customerId, List<OrderItem> items,
                    Long totalCents, OrderStatus status, Instant createdAt) {
}
