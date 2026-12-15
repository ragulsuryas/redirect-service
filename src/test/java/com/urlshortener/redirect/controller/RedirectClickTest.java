package com.urlshortener.redirect.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.urlshortener.redirect.AbstractIntegrationTest;
import com.urlshortener.redirect.TestCodes;
import com.urlshortener.redirect.service.ClickPublisher;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Checks which requests count as a click
@AutoConfigureMockMvc
class RedirectClickTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    ClickPublisher clickPublisher;

    // ids 72 and 73 are the codes TestCodes.codeFor(72) and "1b"
    @BeforeEach
    void insertLinks() {
        jdbc.update("DELETE FROM links WHERE id IN (72, 73)");
        jdbc.update("INSERT INTO links (id, long_url) VALUES (72, 'https://example.com/live')");
        jdbc.update("INSERT INTO links (id, long_url, expires_at) VALUES (73, 'https://example.com/old', ?)",
                Timestamp.from(Instant.now().minus(1, ChronoUnit.DAYS)));
    }

    @Test
    void aRedirectCountsAsAClickWithTheReferrer() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(72)).header("Referer", "https://twitter.com"))
                .andExpect(status().isFound());

        verify(clickPublisher).publish(TestCodes.codeFor(72), "https://twitter.com");
    }

    @Test
    void aRedirectWithoutAReferrerStillCounts() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(72))).andExpect(status().isFound());

        verify(clickPublisher).publish(TestCodes.codeFor(72), null);
    }

    @Test
    void anExpiredLinkIsNotAClick() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(73))).andExpect(status().isGone());

        verify(clickPublisher, never()).publish(any(), any());
    }

    @Test
    void anUnknownLinkIsNotAClick() throws Exception {
        mockMvc.perform(get("/zzzz")).andExpect(status().isNotFound());

        verify(clickPublisher, never()).publish(any(), any());
    }
}
