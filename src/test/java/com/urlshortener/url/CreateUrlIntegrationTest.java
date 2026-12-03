package com.urlshortener.url;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.urlshortener.AppProperties;
import com.urlshortener.code.Base62;
import com.urlshortener.code.CodePermutation;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Story ID 2 (create a short URL). Runs against a real PostgreSQL in Docker. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class CreateUrlIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    UrlRepository repository;
    @Autowired
    TokenService tokenService;
    @Autowired
    AppProperties properties;

    private JsonNode create(String url) throws Exception {
        String body = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateUrlRequest(url))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    @Test
    void AC1_1_validUrlReturns201WithCodeShortUrlAndSecretToken() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com/some/long/path\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").isNotEmpty())
                .andExpect(jsonPath("$.shortUrl").isNotEmpty())
                .andExpect(jsonPath("$.secretToken").isNotEmpty())
                .andExpect(header().exists("Location"));
    }

    @Test
    void AC1_1_locationHeaderIsTheRelativeRedirectPathAndBodyHasAllContractFields() throws Exception {
        var result = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com/contract\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        JsonNode json = objectMapper.readTree(result.getContentAsString());

        assertThat(result.getHeader("Location")).isEqualTo("/" + json.get("code").asText());
        // openapi.yaml marks all six fields as required; expiresAt is present and null (no expiry).
        assertThat(json.fieldNames()).toIterable()
                .containsExactlyInAnyOrder("code", "shortUrl", "originalUrl", "createdAt", "expiresAt", "secretToken");
        assertThat(json.get("expiresAt").isNull()).isTrue();
    }

    @Test
    void AC1_1_shortUrlIsBaseUrlPlusCode() throws Exception {
        JsonNode json = create("http://example.com/a");
        assertThat(json.get("shortUrl").asText()).isEqualTo("http://localhost:8080/" + json.get("code").asText());
    }

    @Test
    void AC1_1_onlyTheHashOfTheTokenIsStored() throws Exception {
        JsonNode json = create("https://example.com/token");
        String token = json.get("secretToken").asText();

        UrlEntity stored = repository.findByCode(json.get("code").asText()).orElseThrow();

        assertThat(stored.getSecretTokenHash()).isNotEqualTo(token);
        assertThat(stored.getSecretTokenHash()).isEqualTo(tokenService.hash(token));
        assertThat(token).hasSizeGreaterThanOrEqualTo(40);
    }

    @Test
    void AC1_1_invalidOrNonHttpUrlsReturn400() throws Exception {
        String[] bad = {"", "   ", "not a url", "ftp://example.com/file", "javascript:alert(1)", "example.com"};
        for (String url : bad) {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new CreateUrlRequest(url))))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(post("/api/urls").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/urls").contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void AC1_2_sameUrlSubmittedTwiceGivesDifferentCodes() throws Exception {
        String first = create("https://example.com/same").get("code").asText();
        String second = create("https://example.com/same").get("code").asText();

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void AC1_3_responseIncludesOriginalUrlAndCreationTime() throws Exception {
        Instant before = Instant.now().minusSeconds(5);

        JsonNode json = create("https://example.com/original?x=1");

        assertThat(json.get("originalUrl").asText()).isEqualTo("https://example.com/original?x=1");
        Instant createdAt = Instant.parse(json.get("createdAt").asText());
        assertThat(createdAt).isBetween(before, Instant.now().plus(Duration.ofSeconds(5)));
        assertThat(repository.findByCode(json.get("code").asText()).orElseThrow().getCreatedAt())
                .isEqualTo(createdAt);
    }

    @Test
    void AC1_4_codeIsSevenBase62CharactersAndCaseSensitive() throws Exception {
        Set<String> codes = new HashSet<>();
        String codeWithLetter = null;
        for (int i = 0; i < 30; i++) {
            String code = create("https://example.com/many/" + i).get("code").asText();
            assertThat(code).matches("^[0-9A-Za-z]{7}$");
            codes.add(code);
            if (codeWithLetter == null && code.chars().anyMatch(Character::isLetter)) {
                codeWithLetter = code;
            }
        }
        assertThat(codes).hasSize(30);

        // Case-sensitive: the same letters in swapped case are a different (unknown) code.
        assertThat(codeWithLetter).isNotNull();
        assertThat(repository.findByCode(codeWithLetter)).isPresent();
        assertThat(repository.findByCode(swapCase(codeWithLetter))).isEmpty();
    }

    @Test
    void AC1_4_codeIsThePermutedSequenceValueNotTheRawSequenceValue() throws Exception {
        // ADR-002: code = base62(permute(nextval)), padded to 7 characters.
        JsonNode json = create("https://example.com/adr-002");
        String code = json.get("code").asText();
        UrlEntity stored = repository.findByCode(code).orElseThrow();
        CodePermutation permutation = new CodePermutation(properties.codeKey());

        assertThat(permutation.unpermute(Base62.decode(code))).isEqualTo(stored.getId());
        assertThat(code).isNotEqualTo(Base62.encode(stored.getId()));
    }

    private static String swapCase(String value) {
        StringBuilder sb = new StringBuilder();
        for (char c : value.toCharArray()) {
            sb.append(Character.isUpperCase(c) ? Character.toLowerCase(c)
                    : Character.isLowerCase(c) ? Character.toUpperCase(c) : c);
        }
        return sb.toString();
    }
}
