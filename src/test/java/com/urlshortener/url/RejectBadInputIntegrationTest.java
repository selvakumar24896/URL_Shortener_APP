package com.urlshortener.url;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Story ID 5 (reject malformed or oversized input). Runs against a real PostgreSQL in Docker. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class RejectBadInputIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    private ResultActions postRaw(String json) throws Exception {
        return mockMvc.perform(post("/api/urls").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Builds an https URL with exactly the given total length. */
    private static String urlOfLength(int length) {
        String prefix = "https://example.com/";
        return prefix + "a".repeat(length - prefix.length());
    }

    @Test
    void AC5_1_emptyUrlReturns400() throws Exception {
        postRaw("{\"url\":\"\"}").andExpect(status().isBadRequest());
    }

    @Test
    void AC5_1_missingUrlFieldReturns400() throws Exception {
        postRaw("{}").andExpect(status().isBadRequest());
        postRaw("{\"url\":null}").andExpect(status().isBadRequest());
    }

    @Test
    void AC5_2_urlOfExactly2048CharactersIsAccepted() throws Exception {
        postRaw("{\"url\":\"" + urlOfLength(2048) + "\"}").andExpect(status().isCreated());
    }

    @Test
    void AC5_2_urlOf2049CharactersReturns400() throws Exception {
        postRaw("{\"url\":\"" + urlOfLength(2049) + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void AC5_3_stringThatDoesNotParseAsUrlReturns400WithProblemBody() throws Exception {
        // A space in the host makes java.net.URI reject the string.
        postRaw("{\"url\":\"http://exa mple.com/path\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.type").isNotEmpty())
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void AC5_4_bodyThatIsNotValidJsonReturns400() throws Exception {
        postRaw("not json").andExpect(status().isBadRequest());
        postRaw("{\"url\": ").andExpect(status().isBadRequest());
    }
}
