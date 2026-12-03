package com.urlshortener;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under the "app." prefix. Validation runs at startup, so a missing
 * or too-short code key stops the app from starting instead of failing later.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank @Size(min = 16, message = "must be at least 16 characters") String codeKey,
        @NotBlank String baseUrl) {
}
