package com.urlshortener.redirect.config;

import static com.urlshortener.redirect.constant.CacheConstants.KEY_PREFIX;

import com.urlshortener.redirect.model.LinkTarget;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration
@EnableCaching
public class CacheConfig {

    // How entries are stored in Redis: readable JSON, a time limit, and never null
    @Bean
    public RedisCacheConfiguration redisCacheConfiguration(CacheProperties properties) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.linkTtl())
                .prefixCacheNameWith(KEY_PREFIX)
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(LinkTarget.class)));
    }

    // The Redis cache, wrapped so that a Redis failure never breaks a redirect
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory,
                                     RedisCacheConfiguration cacheConfiguration,
                                     CircuitBreaker redisCircuitBreaker,
                                     MeterRegistry meterRegistry) {
        RedisCacheManager redisCacheManager = RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(cacheConfiguration)
                .build();
        redisCacheManager.afterPropertiesSet();
        return new CircuitBreakerCacheManager(redisCacheManager, redisCircuitBreaker, meterRegistry);
    }
}
