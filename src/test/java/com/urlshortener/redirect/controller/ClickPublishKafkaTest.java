package com.urlshortener.redirect.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.urlshortener.redirect.AbstractIntegrationTest;
import com.urlshortener.redirect.TestCodes;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.kafka.KafkaContainer;

// A real redirect with a real Kafka: the click must end up on the clicks topic
@AutoConfigureMockMvc
class ClickPublishKafkaTest extends AbstractIntegrationTest {

    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.8.0");

    static {
        KAFKA.start();
    }

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("app.kafka.enabled", () -> "true");
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    // id 82, and the scrambled code link-service would give it
    @BeforeEach
    void insertLink() {
        jdbc.update("DELETE FROM links WHERE id = 82");
        jdbc.update("INSERT INTO links (id, long_url) VALUES (82, 'https://example.com/kafka')");
    }

    // The first send after startup may be dropped: the producer is still fetching topic metadata and gives up after
    // 200 ms so a redirect is never held up. So we redirect again until a click shows up.
    @Test
    void aRedirectPutsAClickOnTheTopic() throws Exception {
        ConsumerRecord<String, String> click = redirectUntilAClickArrives();

        assertThat(click.key()).isEqualTo(TestCodes.codeFor(82));
        assertThat(click.value()).contains("\"code\":\"" + TestCodes.codeFor(82) + "\"", "\"referrer\":\"https://twitter.com\"", "\"eventId\"", "\"clickedAt\"");
    }

    private ConsumerRecord<String, String> redirectUntilAClickArrives() throws Exception {
        Map<String, Object> config = Map.of(
                "bootstrap.servers", KAFKA.getBootstrapServers(),
                "group.id", "test-" + UUID.randomUUID(),
                "auto.offset.reset", "earliest",
                "key.deserializer", StringDeserializer.class,
                "value.deserializer", StringDeserializer.class);
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(config)) {
            consumer.subscribe(List.of("clicks"));
            long deadline = System.currentTimeMillis() + 30_000;
            while (System.currentTimeMillis() < deadline) {
                mockMvc.perform(get("/" + TestCodes.codeFor(82)).header("Referer", "https://twitter.com")).andExpect(status().isFound());
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(1000))) {
                    return record;
                }
            }
        }
        throw new AssertionError("No click arrived on the clicks topic within 30 seconds");
    }
}
