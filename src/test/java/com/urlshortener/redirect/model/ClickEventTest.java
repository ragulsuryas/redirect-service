package com.urlshortener.redirect.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ClickEventTest {

    @Test
    void buildsAnEventForTheCodeAndReferrer() {
        ClickEvent event = ClickEvent.of("abc", "https://twitter.com");

        assertThat(event.code()).isEqualTo("abc");
        assertThat(event.referrer()).isEqualTo("https://twitter.com");
        assertThat(event.eventId()).isNotNull();
        assertThat(event.clickedAt()).isNotNull();
    }

    @Test
    void everyEventGetsItsOwnId() {
        assertThat(ClickEvent.of("abc", null).eventId()).isNotEqualTo(ClickEvent.of("abc", null).eventId());
    }

    @Test
    void allowsAMissingReferrer() {
        assertThat(ClickEvent.of("abc", null).referrer()).isNull();
    }

    @Test
    void cutsAVeryLongReferrer() {
        assertThat(ClickEvent.of("abc", "x".repeat(1000)).referrer()).hasSize(255);
    }
}
