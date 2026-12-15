package com.urlshortener.redirect.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.urlshortener.redirect.AbstractIntegrationTest;
import com.urlshortener.redirect.constant.CacheConstants;
import com.urlshortener.redirect.model.LinkTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

// Checks that lookups are cached in a real Redis
class LinkLookupCacheTest extends AbstractIntegrationTest {

    @Autowired
    LinkLookupRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    CacheManager cacheManager;

    @Autowired
    StringRedisTemplate redis;

    @BeforeEach
    void clearCache() {
        cacheManager.getCache(CacheConstants.LINKS_CACHE).clear();
        jdbc.update("DELETE FROM links WHERE id IN (2001, 2002)");
    }

    @Test
    void secondLookupIsServedFromRedisNotTheDatabase() {
        jdbc.update("INSERT INTO links (id, long_url) VALUES (2001, 'https://example.com/cached')");

        LinkTarget first = repository.findById(2001).orElseThrow();
        jdbc.update("DELETE FROM links WHERE id = 2001");   // the database no longer has it
        LinkTarget second = repository.findById(2001).orElseThrow();

        assertThat(second).isEqualTo(first);
    }

    @Test
    void storesReadableJsonInRedisUnderAPrefixedKey() {
        jdbc.update("INSERT INTO links (id, long_url) VALUES (2002, 'https://example.com/json')");

        repository.findById(2002);

        String json = redis.opsForValue().get("redirect:links::2002");
        assertThat(json).contains("\"longUrl\":\"https://example.com/json\"");
        assertThat(json).doesNotContain("\"expired\"");   // only real data is stored, not computed values
        assertThat(redis.getExpire("redirect:links::2002")).isPositive();
    }

    @Test
    void unknownLinksAreNotCached() {
        assertThat(repository.findById(2003)).isEmpty();

        assertThat(redis.hasKey("redirect:links::2003")).isFalse();
    }

    @Test
    void aLinkCreatedAfterAMissIsFoundStraightAway() {
        assertThat(repository.findById(2004)).isEmpty();

        jdbc.update("INSERT INTO links (id, long_url) VALUES (2004, 'https://example.com/late')");

        assertThat(repository.findById(2004)).isPresent();
        jdbc.update("DELETE FROM links WHERE id = 2004");
    }
}
