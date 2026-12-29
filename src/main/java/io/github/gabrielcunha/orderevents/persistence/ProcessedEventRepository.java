package io.github.gabrielcunha.orderevents.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ProcessedEventRepository {

    private final JdbcClient jdbc;

    /** @return true if this event had not been seen before */
    public boolean record(UUID eventId) {
        return jdbc.sql("""
                insert into processed_events (event_id)
                values (:eventId)
                on conflict (event_id) do nothing
                """)
                .param("eventId", eventId)
                .update() == 1;
    }
}