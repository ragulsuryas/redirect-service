package com.urlshortener.redirect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

class ClickPublisherTest {

    private KafkaTemplate<String, String> kafka;
    private SimpleMeterRegistry meters;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        kafka = mock(KafkaTemplate.class);
        meters = new SimpleMeterRegistry();
    }

    @Test
    void sendsTheClickToTheClicksTopicWithTheCodeAsKey() {
        when(kafka.send(any(String.class), any(String.class), any(String.class))).thenReturn(CompletableFuture.completedFuture(null));

        publisher(true).publish("abc", "https://twitter.com");

        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(kafka).send(eq("clicks"), eq("abc"), json.capture());
        assertThat(json.getValue()).contains("\"code\":\"abc\"", "\"referrer\":\"https://twitter.com\"", "\"eventId\"", "\"clickedAt\"");
    }

    @Test
    void sendsNothingWhenSwitchedOff() {
        publisher(false).publish("abc", null);

        verify(kafka, never()).send(any(String.class), any(String.class), any(String.class));
    }

    @Test
    void countsAFailedSendAndDoesNotThrow() {
        when(kafka.send(any(String.class), any(String.class), any(String.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        assertThatCode(() -> publisher(true).publish("abc", null)).doesNotThrowAnyException();
        assertThat(meters.counter("clicks.publish.failed").count()).isEqualTo(1);
    }

    @Test
    void countsASendThatThrowsAndDoesNotThrow() {
        when(kafka.send(any(String.class), any(String.class), any(String.class))).thenThrow(new RuntimeException("blocked"));

        assertThatCode(() -> publisher(true).publish("abc", null)).doesNotThrowAnyException();
        assertThat(meters.counter("clicks.publish.failed").count()).isEqualTo(1);
    }

    private ClickPublisher publisher(boolean enabled) {
        return new ClickPublisher(kafka, JsonMapper.builder().build(), meters, enabled);
    }
}
