package com.urlshortener.redirect.model;

import java.time.Instant;

// What the redirect needs to know about a link: where to go, and until when.
// This record is stored in Redis as JSON, so it must only hold real data. Named hasExpired,
// not isExpired, so it is not saved as a field.
public record LinkTarget(String longUrl, Instant expiresAt) {

    public boolean hasExpired() {
        return expiresAt != null && !expiresAt.isAfter(Instant.now());
    }
}
