package com.urlshortener.redirect.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Collection;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

// Gives out caches that are protected by the circuit breaker
public class CircuitBreakerCacheManager implements CacheManager {

    private final CacheManager delegate;
    private final CircuitBreaker circuitBreaker;
    private final MeterRegistry meterRegistry;

    public CircuitBreakerCacheManager(CacheManager delegate, CircuitBreaker circuitBreaker, MeterRegistry meterRegistry) {
        this.delegate = delegate;
        this.circuitBreaker = circuitBreaker;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public Cache getCache(String name) {
        Cache cache = delegate.getCache(name);
        return cache == null ? null : new CircuitBreakerCache(cache, circuitBreaker, meterRegistry);
    }

    @Override
    public Collection<String> getCacheNames() {
        return delegate.getCacheNames();
    }
}
