package com.urlshortener.redirect.config;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;

import static com.urlshortener.redirect.constant.CacheConstants.LOOKUPS_METRIC;

// Wraps a cache so that a broken Redis can never break a redirect.
// - Redis fails: the call behaves like a cache miss, so the lookup falls back to the database.
// - Redis keeps failing: the circuit breaker opens and Redis is skipped, with no waiting for timeouts.
@Slf4j
public class CircuitBreakerCache implements Cache {

    private final Cache delegate;
    private final CircuitBreaker circuitBreaker;
    private final Counter hits;
    private final Counter misses;
    private final Counter skipped;
    private final Counter errors;

    public CircuitBreakerCache(Cache delegate, CircuitBreaker circuitBreaker, MeterRegistry meterRegistry) {
        this.delegate = delegate;
        this.circuitBreaker = circuitBreaker;
        this.hits = lookupCounter(meterRegistry, "hit");
        this.misses = lookupCounter(meterRegistry, "miss");
        this.skipped = lookupCounter(meterRegistry, "skipped");
        this.errors = lookupCounter(meterRegistry, "error");
    }

    // One counter per outcome. Cache hit ratio = hit / (hit + miss).
    private Counter lookupCounter(MeterRegistry meterRegistry, String result) {
        return Counter.builder(LOOKUPS_METRIC).tag("cache", delegate.getName()).tag("result", result).register(meterRegistry);
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public Object getNativeCache() {
        return delegate.getNativeCache();
    }

    // The lookup that every redirect makes, so this is where hits and misses are counted
    @Override
    public ValueWrapper get(Object key) {
        try {
            ValueWrapper found = circuitBreaker.executeSupplier(() -> delegate.get(key));
            (found == null ? misses : hits).increment();
            return found;
        } catch (CallNotPermittedException e) {
            skipped.increment();   // breaker is open: Redis is skipped
            return null;
        } catch (RuntimeException e) {
            errors.increment();
            log.warn("Cache '{}' failed, using the database instead: {}", getName(), e.getMessage());
            return null;
        }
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
