package com.urlshortener.redirect.repository;

import static com.urlshortener.redirect.constant.CacheConstants.LINKS_CACHE;

import com.urlshortener.redirect.model.LinkTarget;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Reads from the links table owned by link-service. This service only ever reads it.
@Repository
public class LinkLookupRepository {

    private static final String FIND_BY_ID_SQL = "SELECT long_url, expires_at FROM links WHERE id = :id";

    private final JdbcClient jdbcClient;

    public LinkLookupRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    // Cached in Redis. Only links that exist are cached, so a link created later is found straight away.
    @Cacheable(cacheNames = LINKS_CACHE, key = "#id", unless = "#result == null")
    public Optional<LinkTarget> findById(long id) {
        return jdbcClient.sql(FIND_BY_ID_SQL)
                .param("id", id)
                .query(this::toLinkTarget)
                .optional();
    }

    private LinkTarget toLinkTarget(ResultSet rs, int rowNumber) throws SQLException {
        String longUrl = rs.getString("long_url");
        Instant expiresAt = toInstant(rs.getObject("expires_at", OffsetDateTime.class));
        return new LinkTarget(longUrl, expiresAt);
    }

    // expires_at is empty for links that never expire
    private Instant toInstant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
