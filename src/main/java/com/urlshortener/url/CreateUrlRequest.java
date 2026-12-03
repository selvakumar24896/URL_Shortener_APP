package com.urlshortener.url;

/** Request body. expiresAt is not read yet (expiry is another story). */
public record CreateUrlRequest(String url) {
}
