package com.urlshortener;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** The permutation key (ADR-002) is required: a missing or short key must stop startup. */
class AppPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class);

    @EnableConfigurationProperties(AppProperties.class)
    static class Config {
    }

    @Test
    void startupFailsWhenCodeKeyIsMissing() {
        runner.withPropertyValues("app.base-url=http://localhost:8080")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void startupFailsWhenCodeKeyIsTooShort() {
        runner.withPropertyValues("app.base-url=http://localhost:8080", "app.code-key=short")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void startupSucceedsWithAKey() {
        runner.withPropertyValues("app.base-url=http://localhost:8080", "app.code-key=0123456789abcdef-test")
                .run(context -> assertThat(context).hasNotFailed());
    }
}
