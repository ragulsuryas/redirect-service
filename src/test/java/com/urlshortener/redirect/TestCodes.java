package com.urlshortener.redirect;

import static com.urlshortener.redirect.constant.CodeConstants.BASE;
import static com.urlshortener.redirect.constant.CodeConstants.BASE62_CHARS;

import com.urlshortener.redirect.service.CodeShuffler;

// Builds the short code for a database id, the way link-service does, so tests do not depend on literal codes.
// Uses the local default key, which is also what the integration tests run with.
public final class TestCodes {

    private static final CodeShuffler SHUFFLER = new CodeShuffler("dev-shuffle-key");

    private TestCodes() {
    }

    public static String codeFor(long id) {
        return encode(SHUFFLER.shuffle(id));
    }

    private static String encode(long number) {
        if (number == 0) {
            return "0";
        }
        StringBuilder code = new StringBuilder();
        for (long rest = number; rest > 0; rest /= BASE) {
            code.append(BASE62_CHARS.charAt((int) (rest % BASE)));
        }
        return code.reverse().toString();
    }
}
