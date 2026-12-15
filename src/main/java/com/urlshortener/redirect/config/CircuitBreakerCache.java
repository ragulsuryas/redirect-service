package com.urlshortener.redirect.config;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;

// Wraps a cache so that a broken Redis can never break a redirect.
// - Redis fails: the call behaves like a cache miss, so the lookup falls back to the database.
// - Redis keeps failing: the circuit breaker opens and Redis is skipped, with no waiting for timeouts.
@Slf4j
public class CircuitBreakerCache implements Cache {

    private final Cache delegate;
    private final CircuitBreaker circuitBreaker;

    public CircuitBreakerCache(Cache delegate, CircuitBreaker circuitBreaker) {
        this.delegate = delegate;
        this.circuitBreaker = circuitBreaker;
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public Object getNativeCache() {
        return delegate.getNativeCache();
    }

    @Override
    public ValueWrapper get(Object key) {
        return protect(() -> delegate.get(key), null);
    }

    @Override
    public <T> T get(Object key, Class<T> type) {
        return protect(() -> delegate.get(key, type), null);
    }

    @Override
    public <T> T get(Object key, Callable<T> valueLoader) {
        return protect(() -> delegate.get(key, valueLoader), loadWithoutCache(key, valueLoader));
    }

    @Override
    public void put(Object key, Object value) {
        protect(() -> {
            delegate.put(key, value);
            return null;
        }, null);
    }

    @Override
    public void evict(Object key) {
        protect(() -> {
            delegate.evict(key);
            return null;
        }, null);
    }

    @Override
    public void clear() {
        protect(() -> {
            delegate.clear();
            return null;
        }, null);
    }

    // Runs a Redis call through the circuit breaker. If it fails or is skipped, the fallback is returned.
    private <T> T protect(Supplier<T> redisCall, T fallback) {
        try {
            return circuitBreaker.executeSupplier(redisCall);
        } catch (CallNotPermittedException e) {
            return fallback;   // breaker is open: Redis is skipped
        } catch (RuntimeException e) {
            log.warn("Cache '{}' failed, using the database instead: {}", getName(), e.getMessage());
            return fallback;
        }
    }

    private <T> T loadWithoutCache(Object key, Callable<T> valueLoader) {
        try {
            return valueLoader.call();
        } catch (Exception e) {
            throw new ValueRetrievalException(key, valueLoader, e);
        }
    }
}
