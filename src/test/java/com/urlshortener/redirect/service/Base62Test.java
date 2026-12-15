package com.urlshortener.redirect.service;

import static com.urlshortener.redirect.constant.CodeConstants.MAX_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

// These examples are the same as in link-service's Base62Test. If one side changes, its tests fail.
class Base62Test {

    @Test
    void decodesCodes() {
        assertThat(Base62.decode("0")).isEqualTo(0);
        assertThat(Base62.decode("1")).isEqualTo(1);
        assertThat(Base62.decode("a")).isEqualTo(10);
        assertThat(Base62.decode("Z")).isEqualTo(61);
        assertThat(Base62.decode("10")).isEqualTo(62);
        assertThat(Base62.decode("ZZZZZZZ")).isEqualTo(MAX_ID);
    }

    @Test
    void rejectsInvalidCodes() {
        assertThatThrownBy(() -> Base62.decode(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62.decode("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62.decode("abc-def")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62.decode("ZZZZZZZZ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62.decode("01")).isInstanceOf(IllegalArgumentException.class);
    }
}
