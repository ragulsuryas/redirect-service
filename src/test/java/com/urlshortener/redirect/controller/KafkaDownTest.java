package com.urlshortener.redirect.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.urlshortener.redirect.AbstractIntegrationTest;
import com.urlshortener.redirect.TestCodes;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

// Kafka is switched on but nothing is listening: redirects must still work, and quickly
@AutoConfigureMockMvc
class KafkaDownTest extends AbstractIntegrationTest {

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("app.kafka.enabled", () -> "true");
        registry.add("spring.kafka.bootstrap-servers", () -> "localhost:1");   // nothing runs here
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MeterRegistry meters;

    // id 83, and the scrambled code link-service would give it
    @BeforeEach
    void insertLink() {
        jdbc.update("DELETE FROM links WHERE id = 83");
        jdbc.update("INSERT INTO links (id, long_url) VALUES (83, 'https://example.com/down')");
    }

    @Test
    void redirectsStillWorkAndStayFastWhenKafkaIsDown() throws Exception {
        long start = System.nanoTime();
        mockMvc.perform(get("/" + TestCodes.codeFor(83))).andExpect(status().isFound());
        Duration took = Duration.ofNanos(System.nanoTime() - start);

        assertThat(took).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void theDroppedClickIsCounted() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(83))).andExpect(status().isFound());

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(meters.counter("clicks.publish.failed").count()).isGreaterThanOrEqualTo(1));
    }
}
