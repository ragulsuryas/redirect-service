package com.urlshortener.redirect.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.urlshortener.redirect.AbstractIntegrationTest;
import com.urlshortener.redirect.TestCodes;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

// Full flow with a real database: HTTP request -> controller -> service -> PostgreSQL
@AutoConfigureMockMvc
class RedirectControllerTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    // ids 62, 63 and 64, and the scrambled codes link-service would give them
    @BeforeEach
    void insertLinks() {
        jdbc.update("DELETE FROM links WHERE id IN (62, 63, 64)");
        jdbc.update("INSERT INTO links (id, long_url) VALUES (62, 'https://example.com/some/long/path?x=1')");
        jdbc.update("INSERT INTO links (id, long_url, expires_at) VALUES (63, 'https://example.com/old', ?)",
                Timestamp.from(Instant.now().minus(1, ChronoUnit.DAYS)));
        jdbc.update("INSERT INTO links (id, long_url, expires_at) VALUES (64, 'https://example.com/new', ?)",
                Timestamp.from(Instant.now().plus(1, ChronoUnit.DAYS)));
    }

    @Test
    void redirectsToTheLongUrl() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(62)))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/some/long/path?x=1"));
    }

    @Test
    void redirectsWhenTheExpiryIsInTheFuture() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(64)))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/new"));
    }

    @Test
    void returns410ForAnExpiredLink() throws Exception {
        mockMvc.perform(get("/" + TestCodes.codeFor(63)))
                .andExpect(status().isGone())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Link expired"));
    }

    @Test
    void returns404ForAnUnknownCode() throws Exception {
        mockMvc.perform(get("/zzzzz"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Link not found"));
    }

    @Test
    void returns404ForACodeThatIsNotValidBase62() throws Exception {
        mockMvc.perform(get("/abc-def"))
                .andExpect(status().isNotFound());
    }
}
