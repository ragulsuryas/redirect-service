package com.urlshortener.redirect.service;

import com.urlshortener.redirect.exception.LinkExpiredException;
import com.urlshortener.redirect.exception.LinkNotFoundException;
import com.urlshortener.redirect.model.LinkTarget;
import com.urlshortener.redirect.repository.LinkLookupRepository;
import org.springframework.stereotype.Service;

@Service
public class RedirectService {

    private final LinkLookupRepository linkLookupRepository;
    private final CodeShuffler codeShuffler;

    public RedirectService(LinkLookupRepository linkLookupRepository, CodeShuffler codeShuffler) {
        this.linkLookupRepository = linkLookupRepository;
        this.codeShuffler = codeShuffler;
    }

    // Returns the long URL for a short code, or throws if it is unknown or expired
    public String resolve(String code) {
        long id = decodeOrNotFound(code);
        LinkTarget target = linkLookupRepository.findById(id)
                .orElseThrow(() -> new LinkNotFoundException("Link not found"));

        checkNotExpired(target);
        return target.longUrl();
    }

    // A code that is not valid Base62 can never exist, so it is simply "not found". Otherwise undo the scramble to get the id.
    private long decodeOrNotFound(String code) {
        try {
            return codeShuffler.unshuffle(Base62.decode(code));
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
