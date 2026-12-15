package com.urlshortener.redirect.constant;

// Must stay identical to CodeConstants in link-service. The two services share this as a contract.
public final class CodeConstants {

    public static final String BASE62_CHARS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    public static final int BASE = 62;

    public static final int MAX_CODE_LENGTH = 7;

    // 62^7 - 1, the biggest number that fits in 7 characters
    public static final long MAX_ID = 3_521_614_606_207L;

    // The scramble works on 42-bit numbers (62^7 is just under 2^42), cut into two halves of 21 bits.
    // These must stay identical in link-service, or the two services will disagree about codes.
    public static final int SHUFFLE_HALF_BITS = 21;

    public static final int SHUFFLE_ROUNDS = 4;

    private CodeConstants() {
    }
}
