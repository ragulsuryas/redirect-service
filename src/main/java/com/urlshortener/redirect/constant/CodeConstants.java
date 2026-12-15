package com.urlshortener.redirect.constant;

// Must stay identical to CodeConstants in link-service. The two services share this as a contract.
public final class CodeConstants {

    public static final String BASE62_CHARS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    public static final int BASE = 62;

    public static final int MAX_CODE_LENGTH = 7;

    // 62^7 - 1, the biggest number that fits in 7 characters
    public static final long MAX_ID = 3_521_614_606_207L;

    private CodeConstants() {
    }
}
