package com.urlshortener.url;

import com.urlshortener.AppProperties;
import com.urlshortener.code.CodeGenerator;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UrlService {

    static final int MAX_URL_LENGTH = 2048;

    private final UrlRepository repository;
    private final CodeGenerator codeGenerator;
    private final TokenService tokenService;
    private final String baseUrl;

    public UrlService(UrlRepository repository, CodeGenerator codeGenerator,
                      TokenService tokenService, AppProperties properties) {
        this.repository = repository;
        this.codeGenerator = codeGenerator;
        this.tokenService = tokenService;
        this.baseUrl = stripTrailingSlash(properties.baseUrl());
    }

    @Transactional
    public CreateUrlResponse create(String rawUrl) {
        String url = validate(rawUrl);

        long sequenceValue = repository.nextSequenceValue();
        String code = codeGenerator.codeFor(sequenceValue);
        String token = tokenService.newToken();
        // The app sets created_at (backlog task 34). Postgres keeps microseconds, so cut to
        // microseconds here; then the response shows exactly what was stored.
        Instant createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

        repository.save(new UrlEntity(sequenceValue, code, url, createdAt, tokenService.hash(token)));

        return new CreateUrlResponse(code, baseUrl + "/" + code, url, createdAt, null, token);
    }

    /**
     * Checks length, scheme (http or https only), host (present, not private) and returns the
     * trimmed URL with the scheme lowercased. Stories 2, 5 and 10.
     */
    private static String validate(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new InvalidUrlException("url is required");
        }
        String url = rawUrl.trim();
        // Same limit as the original_url column (VARCHAR(2048)) and NFR-7.
        if (url.length() > MAX_URL_LENGTH) {
            throw new InvalidUrlException("url is longer than " + MAX_URL_LENGTH + " characters");
        }
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (scheme == null) {
                throw new InvalidUrlException("The URL must start with http:// or https://.");
            }
            boolean httpOrHttps = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            if (!httpOrHttps) {
                throw new InvalidUrlException(
                        "Scheme " + scheme + " is not allowed. Only http and https are accepted.");
            }
            String host = uri.getHost();
            if (host == null) {
                throw new InvalidUrlException("The URL must have a host.");
            }
            if (PrivateHosts.isPrivate(host)) {
                throw new InvalidUrlException("Private, loopback and link-local hosts are not allowed.");
            }
            // Lowercase only the scheme (AC4.2); the rest stays exactly as submitted.
            return scheme.toLowerCase(Locale.ROOT) + url.substring(scheme.length());
        } catch (URISyntaxException e) {
            throw new InvalidUrlException("url is not a valid URL");
        }
    }

    private static String stripTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
