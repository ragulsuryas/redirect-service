package com.urlshortener.redirect.model;

import com.urlshortener.redirect.constant.KafkaConstants;
import java.time.Instant;
import java.util.UUID;

// One click, sent to analytics-service through Kafka. The field names are a contract between the two services.
public record ClickEvent(UUID eventId, String code, Instant clickedAt, String referrer) {

    // A new event for a click happening now. The id lets analytics ignore it if Kafka delivers it twice.
    public static ClickEvent of(String code, String referrer) {
        return new ClickEvent(UUID.randomUUID(), code, Instant.now(), shortened(referrer));
    }

    private static String shortened(String referrer) {
        if (referrer == null || referrer.length() <= KafkaConstants.MAX_REFERRER_LENGTH) {
            return referrer;
        }
        return referrer.substring(0, KafkaConstants.MAX_REFERRER_LENGTH);
    }
}
