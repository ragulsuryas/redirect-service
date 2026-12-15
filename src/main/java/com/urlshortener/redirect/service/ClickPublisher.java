package com.urlshortener.redirect.service;

import com.urlshortener.redirect.constant.KafkaConstants;
import com.urlshortener.redirect.model.ClickEvent;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

// Sends a click to Kafka for analytics-service. A click is never worth breaking or slowing a redirect,
// so this never waits for Kafka and never throws.
@Slf4j
@Service
public class ClickPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper jsonMapper;
    private final boolean enabled;
    private final Counter sentClicks;
    private final Counter failedClicks;

    public ClickPublisher(KafkaTemplate<String, String> kafka,
                          JsonMapper jsonMapper,
                          MeterRegistry meterRegistry,
                          @Value("${app.kafka.enabled}") boolean enabled) {
        this.kafka = kafka;
        this.jsonMapper = jsonMapper;
        this.enabled = enabled;
        this.sentClicks = meterRegistry.counter("clicks.published");
        this.failedClicks = meterRegistry.counter("clicks.publish.failed");
    }

    // The code is the message key, so all clicks for one link stay in order
    public void publish(String code, String referrer) {
        if (!enabled) {
            return;
        }
        try {
            ClickEvent event = ClickEvent.of(code, referrer);
            kafka.send(KafkaConstants.CLICKS_TOPIC, code, jsonMapper.writeValueAsString(event))
                    .whenComplete((result, error) -> onSent(error));
        } catch (RuntimeException e) {
            onFailed(e);
        }
    }

    private void onSent(Throwable error) {
        if (error != null) {
            onFailed(error);
            return;
        }
        sentClicks.increment();
    }

    // The click is dropped. The counter shows how many, and the redirect carries on.
    private void onFailed(Throwable error) {
        failedClicks.increment();
        log.warn("Could not send a click to Kafka: {}", error.getMessage());
    }
}
