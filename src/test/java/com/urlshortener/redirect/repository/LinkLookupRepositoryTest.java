package com.urlshortener.redirect.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.urlshortener.redirect.AbstractIntegrationTest;
import com.urlshortener.redirect.model.LinkTarget;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class LinkLookupRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    LinkLookupRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void findsALinkThatNeverExpires() {
        jdbc.update("INSERT INTO links (id, long_url) VALUES (1001, 'https://example.com/a')");

        LinkTarget target = repository.findById(1001).orElseThrow();

        assertThat(target.longUrl()).isEqualTo("https://example.com/a");
        assertThat(target.expiresAt()).isNull();
    }

    @Test
    void findsALinkWithAnExpiry() {
        Instant expiresAt = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        jdbc.update("INSERT INTO links (id, long_url, expires_at) VALUES (1002, 'https://example.com/b', ?)",
                java.sql.Timestamp.from(expiresAt));

        LinkTarget target = repository.findById(1002).orElseThrow();

        assertThat(target.expiresAt()).isEqualTo(expiresAt);
    }

    @Test
    void returnsEmptyForAnUnknownId() {
        assertThat(repository.findById(999_999)).isEmpty();
    }
}
