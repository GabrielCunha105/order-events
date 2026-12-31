package io.github.gabrielcunha.orderevents.integration;

import io.github.gabrielcunha.orderevents.TestcontainersConfiguration;
import io.github.gabrielcunha.orderevents.config.KafkaTopicsConfig;
import io.github.gabrielcunha.orderevents.domain.Order;
import io.github.gabrielcunha.orderevents.domain.OrderItem;
import io.github.gabrielcunha.orderevents.domain.OrderService;
import io.github.gabrielcunha.orderevents.domain.OrderStatus;
import io.github.gabrielcunha.orderevents.events.OrderCreated;
import io.github.gabrielcunha.orderevents.persistence.OrderRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.testcontainers.kafka.KafkaContainer;

import static io.github.gabrielcunha.orderevents.config.KafkaTopicsConfig.ORDERS_V1;
import static java.util.concurrent.TimeUnit.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderEventFlowIntegrationTests {
    @Autowired OrderService ordersService;
    @Autowired OrderRepository ordersRepository;
    @Autowired KafkaTemplate<String, OrderCreated> kafka;
    @Autowired KafkaContainer kafkaContainer;
    @Autowired KafkaAdmin kafkaAdmin;
    @Autowired JdbcClient jdbc;

    @Value("${spring.kafka.consumer.group-id}") String groupId;

    private ConsumerRecord<String, String> awaitDltRecord(String orderId) {
        try (KafkaConsumer<String, String> c = new KafkaConsumer<>(Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers(),
            ConsumerConfig.GROUP_ID_CONFIG, "dlt-test-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class))) {
            c.subscribe(List.of(KafkaTopicsConfig.ORDERS_V1_DLT));
            return await().atMost(30, SECONDS).until(
                () -> {
                    for (ConsumerRecord<String, String> r : c.poll(Duration.ofMillis(500))) {
                        if (r.value().contains(orderId)) {
                            return Optional.of(r);
                        }
                    }
                    return Optional.<ConsumerRecord<String, String>>empty();
                },
                Optional::isPresent).orElseThrow();
        }
    }

    private void awaitConsumed(SendResult<String, OrderCreated> last) {
        TopicPartition tp = new TopicPartition(ORDERS_V1, last.getRecordMetadata().partition());
        long targetOffset = last.getRecordMetadata().offset() + 1;  // committed offset is "next to read"

        try (AdminClient admin = AdminClient.create(kafkaAdmin.getConfigurationProperties())) {
            await().atMost(20, SECONDS).pollInterval(100, MILLISECONDS)
                .untilAsserted(() -> {
                    OffsetAndMetadata committed = admin.listConsumerGroupOffsets(groupId)
                        .partitionsToOffsetAndMetadata().get().get(tp);
                    assertThat(committed).as("committed offset for %s", tp).isNotNull();
                    assertThat(committed.offset())
                        .as("group %s committed offset for %s", groupId, tp)
                        .isGreaterThanOrEqualTo(targetOffset);
                });
        }
    }

    private Order newOrder() {
        return new Order(UUID.randomUUID(), UUID.randomUUID(),
                         List.of(new OrderItem("A-1", 2, 1500)), 3000L, OrderStatus.PENDING, Instant.now());
    }

    @Test
    void happyPath() {
        Order order = newOrder();

        ordersService.create(order);

        await()
            .atMost(20, SECONDS)
            .until(() -> ordersRepository.findById(order.id()).orElseThrow().status() == OrderStatus.PROCESSED);
    }

    @Test
    void duplicateDelivery() throws Exception {
        Order order = newOrder();
        OrderCreated event = OrderCreated.fromOrder(order);

        ordersRepository.insert(order);

        kafka.send(ORDERS_V1, order.id().toString(), event).get();
        var duplicate = kafka.send(ORDERS_V1, order.id().toString(), event).get();

        await()
            .atMost(20, SECONDS)
            .until(() -> ordersRepository.findById(order.id()).orElseThrow().status() == OrderStatus.PROCESSED);

        awaitConsumed(duplicate);

        assertThat(jdbc.sql("select count(*) from processed_events where event_id = :id")
                   .param("id", event.eventId()).query(Long.class).single()).isEqualTo(1L);
    }

    @Test
    void poisonToDlt() throws Exception {
        Order order = newOrder(); // <- Not inserted
        OrderCreated event = OrderCreated.fromOrder(order);

        kafka.send(ORDERS_V1, order.id().toString(), event).get();

        var dltRecord = awaitDltRecord(order.id().toString());

        assertThat(dltRecord.value()).contains(order.id().toString());

    }

    @Test
    void recordAfterPoisonProcessed() throws Exception {
        Order poison = newOrder();
        OrderCreated poisonEvent = OrderCreated.fromOrder(poison);

        Order good = newOrder();
        ordersRepository.insert(good);

        kafka.send(ORDERS_V1, 0, poison.id().toString(), poisonEvent).get();
        kafka.send(ORDERS_V1, 0, good.id().toString(), OrderCreated.fromOrder(good)).get();

        awaitDltRecord(poison.id().toString());
        await()
            .atMost(20, SECONDS)
            .until(() -> ordersRepository.findById(good.id()).orElseThrow().status() == OrderStatus.PROCESSED);
    }

}
