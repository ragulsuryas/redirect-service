package com.urlshortener.redirect.controller;

import com.urlshortener.redirect.service.ClickPublisher;
import com.urlshortener.redirect.service.RedirectService;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RedirectController {

    private final RedirectService redirectService;
    private final ClickPublisher clickPublisher;

    public RedirectController(RedirectService redirectService, ClickPublisher clickPublisher) {
        this.redirectService = redirectService;
        this.clickPublisher = clickPublisher;
    }

    // 302 (not 301) so browsers do not cache the redirect. We can still count clicks and change links later.
    @GetMapping("/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code,
                                         @RequestHeader(value = HttpHeaders.REFERER, required = false) String referrer) {
        String longUrl = redirectService.resolve(code);
        clickPublisher.publish(code, referrer);   // only reached for a link that exists, so 404 and 410 are not counted
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(longUrl)).build();
    }
}
