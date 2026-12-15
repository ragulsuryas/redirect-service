package com.urlshortener.redirect.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

// Settings from application.yml under "app.cache"
@ConfigurationProperties(prefix = "app.cache")
public record CacheProperties(Duration linkTtl) {
}
