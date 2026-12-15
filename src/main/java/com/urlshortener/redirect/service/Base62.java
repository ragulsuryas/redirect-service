package com.urlshortener.redirect.service;

import static com.urlshortener.redirect.constant.CodeConstants.BASE;
import static com.urlshortener.redirect.constant.CodeConstants.BASE62_CHARS;
import static com.urlshortener.redirect.constant.CodeConstants.MAX_CODE_LENGTH;

// Only decoding is needed here. Encoding happens in link-service when a link is created.
public final class Base62 {

    private Base62() {
    }

    // Turns a short code back into the number, e.g. "10" -> 62
    public static long decode(String code) {
        validateCode(code);

        long id = 0;
        for (char c : code.toCharArray()) {
            id = id * BASE + digitOf(c);
        }
        return id;
    }

    // Position of a character in the alphabet, e.g. 'a' -> 10
    private static int digitOf(char c) {
        int digit = BASE62_CHARS.indexOf(c);
        if (digit == -1) {
            throw new IllegalArgumentException("Invalid character in code: " + c);
        }
        return digit;
    }

    // The code must be 1 to 7 characters and must not start with 0 (so "01" is not the same as "1")
    private static void validateCode(String code) {
        if (code == null || code.isEmpty() || code.length() > MAX_CODE_LENGTH) {
            throw new IllegalArgumentException("Invalid code: " + code);
        }
        if (code.length() > 1 && code.startsWith("0")) {
            throw new IllegalArgumentException("Invalid code: " + code);
        }
    }
}
