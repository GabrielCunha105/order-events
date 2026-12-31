package io.github.gabrielcunha.orderevents.integration;

import io.github.gabrielcunha.orderevents.TestcontainersConfiguration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderApiIntegrationTests {

    @Autowired MockMvc mvc;

    private static final String VALID = """
            {"customerId":"8b5e0f0a-6a1e-4d3c-9a71-0b9f5c9d2e11",
            "items":[{"sku":"A-1","quantity":2,"unitPriceCents":1500}],
            "totalCents":3000}
            """;

    static Stream<String> invalidBodies() {
        return Stream.of(
            // empty items
            "{\"customerId\":\"8b5e0f0a-6a1e-4d3c-9a71-0b9f5c9d2e11\",\"items\":[],\"totalCents\":3000}",
            // quantity 0
            "{\"customerId\":\"8b5e0f0a-6a1e-4d3c-9a71-0b9f5c9d2e11\",\"items\":[{\"sku\":\"A-1\",\"quantity\":0,\"unitPriceCents\":1500}],\"totalCents\":3000}",
            // missing totalCents
            "{\"customerId\":\"8b5e0f0a-6a1e-4d3c-9a71-0b9f5c9d2e11\",\"items\":[{\"sku\":\"A-1\",\"quantity\":2,\"unitPriceCents\":1500}]}",
            // blank sku
            "{\"customerId\":\"8b5e0f0a-6a1e-4d3c-9a71-0b9f5c9d2e11\",\"items\":[{\"sku\":\"\",\"quantity\":2,\"unitPriceCents\":1500}],\"totalCents\":3000}",
            // missing customerId
            "{\"items\":[{\"sku\":\"A-1\",\"quantity\":2,\"unitPriceCents\":1500}],\"totalCents\":3000}"
        );
    }

    @Test
    void createsOrder() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(VALID))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    void rejectsInvalid(String body) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());
    }
}

