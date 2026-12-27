package io.github.gabrielcunha.orderevents.persistence;

import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderItem;
import io.github.gabrielcunha.orderevents.domain.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Repository
public class OrderRepository {

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public void insert(Order order) {
        jdbc.sql("""
                insert into orders (id, customer_id, total_cents, status, items, created_at)
                values (:id, :customerId, :totalCents, :status, cast(:items as jsonb), :createdAt)
                """)
                .param("id", order.id())
                .param("customerId", order.customerId())
                .param("totalCents", order.totalCents())
                .param("status", order.status().name())
                .param("items", writeItems(order.items()))
                .param("createdAt", OffsetDateTime.ofInstant(order.createdAt(), ZoneOffset.UTC))
                .update();
    }

    public Optional<Order> findById(UUID id) {
        return jdbc.sql("""
                select id, customer_id, total_cents, status, items, created_at
                from orders
                where id = :id
                """)
                .param("id", id)
                .query(this::mapRow)
                .optional();
    }

    public boolean markProcessed(UUID orderId) {
        return jdbc.sql("""
                update orders
                set status = 'PROCESSED'
                where id = :id and status = 'PENDING'
                """)
                .param("id", orderId)
                .update() == 1;
    }

    private Order mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Order(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                readItems(rs.getString("items")),
                rs.getLong("total_cents"),
                OrderStatus.valueOf(rs.getString("status")),
                rs.getObject("created_at", OffsetDateTime.class).toInstant()
        );
    }

    private String writeItems(List<OrderItem> items) {
        try {
            return json.writeValueAsString(items);
        } catch (Exception e) {
            throw new IllegalStateException("could not serialize order items", e);
        }
    }

    private List<OrderItem> readItems(String itemsJson) {
        try {
            return Arrays.asList(json.readValue(itemsJson, OrderItem[].class));
        } catch (Exception e) {
            throw new IllegalStateException("could not deserialize order items", e);
        }
    }
}
