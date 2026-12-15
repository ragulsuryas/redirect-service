package com.urlshortener.redirect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.urlshortener.redirect.TestCodes;
import com.urlshortener.redirect.exception.LinkExpiredException;
import com.urlshortener.redirect.exception.LinkNotFoundException;
import com.urlshortener.redirect.model.LinkTarget;
import com.urlshortener.redirect.repository.LinkLookupRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RedirectServiceTest {

    @Mock
    LinkLookupRepository repository;

    @Spy
    CodeShuffler codeShuffler = new CodeShuffler("dev-shuffle-key");

    @InjectMocks
    RedirectService redirectService;

    @Test
    void returnsTheLongUrlForAKnownCode() {
        // the scrambled code for id 62
        when(repository.findById(62)).thenReturn(Optional.of(new LinkTarget("https://example.com", null)));

        assertThat(redirectService.resolve(TestCodes.codeFor(62))).isEqualTo("https://example.com");
    }

    @Test
    void returnsTheLongUrlWhenTheExpiryIsInTheFuture() {
        Instant tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);
        when(repository.findById(62)).thenReturn(Optional.of(new LinkTarget("https://example.com", tomorrow)));

        assertThat(redirectService.resolve(TestCodes.codeFor(62))).isEqualTo("https://example.com");
    }

    @Test
    void throwsNotFoundForAnUnknownCode() {
        when(repository.findById(62)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> redirectService.resolve(TestCodes.codeFor(62))).isInstanceOf(LinkNotFoundException.class);
    }

    @Test
    void throwsNotFoundForAnInvalidCodeWithoutTouchingTheDatabase() {
        assertThatThrownBy(() -> redirectService.resolve("abc-def")).isInstanceOf(LinkNotFoundException.class);

        verifyNoInteractions(repository);
    }

    @Test
    void throwsExpiredForAnExpiredLink() {
        Instant yesterday = Instant.now().minus(1, ChronoUnit.DAYS);
        when(repository.findById(62)).thenReturn(Optional.of(new LinkTarget("https://example.com", yesterday)));

        assertThatThrownBy(() -> redirectService.resolve(TestCodes.codeFor(62))).isInstanceOf(LinkExpiredException.class);
    }
}
