package com.urlshortener.redirect.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.Cache.ValueWrapper;
import org.springframework.data.redis.RedisConnectionFailureException;

class CircuitBreakerCacheTest {

    Cache redis = mock(Cache.class);
    CircuitBreaker breaker = new ResilienceConfig().redisCircuitBreaker();
    SimpleMeterRegistry meters = new SimpleMeterRegistry();
    CircuitBreakerCache cache;

    @BeforeEach
    void setUp() {
        when(redis.getName()).thenReturn("links");
        cache = new CircuitBreakerCache(redis, breaker, meters);
    }

    @Test
    void passesCallsThroughWhenRedisWorks() {
        ValueWrapper stored = () -> "value";
        when(redis.get("key")).thenReturn(stored);

        assertThat(cache.get("key")).isSameAs(stored);

        cache.put("key", "value");
        verify(redis).put("key", "value");
    }

    @Test
    void aRedisFailureLooksLikeACacheMissInsteadOfAnError() {
        when(redis.get(any())).thenThrow(new RedisConnectionFailureException("Redis is down"));

        assertThat(cache.get("key")).isNull();
    }

    @Test
    void failedWritesAndEvictsAreIgnored() {
        org.mockito.Mockito.doThrow(new RedisConnectionFailureException("Redis is down"))
                .when(redis).put(any(), any());
        org.mockito.Mockito.doThrow(new RedisConnectionFailureException("Redis is down"))
                .when(redis).evict(any());

        cache.put("key", "value");   // no exception
        cache.evict("key");          // no exception
    }

    @Test
    void stopsCallingRedisOnceTheCircuitBreakerOpens() {
        when(redis.get(any())).thenThrow(new RedisConnectionFailureException("Redis is down"));

        for (int i = 0; i < 20; i++) {
            cache.get("key");
        }

        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        verify(redis, times(5)).get("key");   // only the first 5 calls reached Redis, the other 15 were skipped
        assertThat(breaker.getMetrics().getNumberOfNotPermittedCalls()).isEqualTo(15);
    }

    @Test
    void theLoaderIsStillCalledWhenRedisIsDown() throws Exception {
        when(redis.get(any(), any(java.util.concurrent.Callable.class)))
                .thenThrow(new RedisConnectionFailureException("Redis is down"));

        String value = cache.get("key", () -> "loaded from the database");

        assertThat(value).isEqualTo("loaded from the database");
    }

    private double lookups(String result) {
        return meters.counter("redirect.cache.lookups", "cache", "links", "result", result).count();
    }

    @Test
    void countsHitsMissesErrorsAndSkippedLookups() {
        when(redis.get("known")).thenReturn(() -> "value");
        when(redis.get("unknown")).thenReturn(null);

        cache.get("known");
        cache.get("known");
        cache.get("unknown");

        assertThat(lookups("hit")).isEqualTo(2);
        assertThat(lookups("miss")).isEqualTo(1);

        when(redis.get("broken")).thenThrow(new RedisConnectionFailureException("Redis is down"));
        for (int i = 0; i < 12; i++) {
            cache.get("broken");   // the first calls fail, then the breaker opens and the rest are skipped
        }

        assertThat(lookups("error")).isGreaterThan(0);
        assertThat(lookups("skipped")).isGreaterThan(0);
    }
}
