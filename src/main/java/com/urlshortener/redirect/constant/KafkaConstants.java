package com.urlshortener.redirect.constant;

// Must stay identical to KafkaConstants in analytics-service. The two services share this as a contract.
public final class KafkaConstants {

    // The topic that click events are sent to
    public static final String CLICKS_TOPIC = "clicks";

    // Longer referrers are cut, so one huge header cannot bloat a message
    public static final int MAX_REFERRER_LENGTH = 255;

    private KafkaConstants() {
    }
}
