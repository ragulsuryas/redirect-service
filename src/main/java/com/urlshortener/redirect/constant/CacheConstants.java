package com.urlshortener.redirect.constant;

public final class CacheConstants {

    // Name of the cache that holds link targets, keyed by link id
    public static final String LINKS_CACHE = "links";

    // Redis keys look like  redirect:links::62
    public static final String KEY_PREFIX = "redirect:";

    private CacheConstants() {
    }
}
