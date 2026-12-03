package com.urlshortener.url;

import java.time.Instant;

/** Matches CreateUrlResponse in docs/LLD/openapi.yaml. expiresAt is always null until the expiry story. */
public record CreateUrlResponse(
        String code,
        String shortUrl,
        String originalUrl,
        Instant createdAt,
        Instant expiresAt,
        String secretToken) {
}
