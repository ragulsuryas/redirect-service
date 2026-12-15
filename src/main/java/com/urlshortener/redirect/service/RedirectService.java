package com.urlshortener.redirect.service;

import com.urlshortener.redirect.exception.LinkExpiredException;
import com.urlshortener.redirect.exception.LinkNotFoundException;
import com.urlshortener.redirect.model.LinkTarget;
import com.urlshortener.redirect.repository.LinkLookupRepository;
import org.springframework.stereotype.Service;

@Service
public class RedirectService {

    private final LinkLookupRepository linkLookupRepository;

    public RedirectService(LinkLookupRepository linkLookupRepository) {
        this.linkLookupRepository = linkLookupRepository;
    }

    // Returns the long URL for a short code, or throws if it is unknown or expired
    public String resolve(String code) {
        long id = decodeOrNotFound(code);
        LinkTarget target = linkLookupRepository.findById(id)
                .orElseThrow(() -> new LinkNotFoundException("Link not found"));

        checkNotExpired(target);
        return target.longUrl();
    }

    // A code that is not valid Base62 can never exist, so it is simply "not found"
    private long decodeOrNotFound(String code) {
        try {
            return Base62.decode(code);
        } catch (IllegalArgumentException e) {
            throw new LinkNotFoundException("Link not found");
        }
    }

    private void checkNotExpired(LinkTarget target) {
        if (target.hasExpired()) {
            throw new LinkExpiredException("Link has expired");
        }
    }
}
