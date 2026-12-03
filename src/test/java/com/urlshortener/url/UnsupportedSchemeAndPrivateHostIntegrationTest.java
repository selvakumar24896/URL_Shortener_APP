package com.urlshortener.url;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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

/** Story ID 10 (reject unsupported scheme and private hosts). Runs against a real PostgreSQL in Docker. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class UnsupportedSchemeAndPrivateHostIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    private ResultActions postUrl(String url) throws Exception {
        return mockMvc.perform(post("/api/urls")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"" + url + "\"}"));
    }

    private static ResultActions expectProblem400(ResultActions result) throws Exception {
        return result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.type").isNotEmpty())
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com/file",
            "javascript:alert(1)",
            "file:///etc/passwd",
            "data:text/plain;base64,SGVsbG8="
    })
    void AC4_1_schemeOtherThanHttpOrHttpsReturns400WithProblemBody(String url) throws Exception {
        expectProblem400(postUrl(url));
    }

    @Test
    void AC4_2_uppercaseSchemeIsAcceptedAndStoredLowercased() throws Exception {
        postUrl("HTTP://example.com")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalUrl").value("http://example.com"));
    }

    @Test
    void AC4_2_onlyTheSchemeIsLowercasedRestOfUrlIsKeptAsSubmitted() throws Exception {
        postUrl("HttpS://Example.com/Path?Q=A#Frag")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalUrl").value("https://Example.com/Path?Q=A#Frag"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://", "https://", "http:///path"})
    void AC4_3_httpWithNoHostReturns400(String url) throws Exception {
        expectProblem400(postUrl(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {"example.com", "example.com/path", "//example.com", "www.example.com:8080/x"})
    void AC4_4_urlWithNoSchemeReturns400WithProblemBody(String url) throws Exception {
        expectProblem400(postUrl(url));
    }

    /** One row per range in AC4.5, plus the first and last address of each IPv4 range where useful. */
    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
            "localhost            | http://localhost/",
            "localhost uppercase  | http://LOCALHOST:8080/x",
            "127.0.0.0/8          | http://127.0.0.1/",
            "127.0.0.0/8 end      | http://127.255.255.254/",
            "10.0.0.0/8           | http://10.1.2.3/",
            "172.16.0.0/12        | http://172.16.0.1/",
            "172.16.0.0/12 end    | http://172.31.255.255/",
            "192.168.0.0/16       | http://192.168.1.1/",
            "169.254.0.0/16       | http://169.254.169.254/",
            "0.0.0.0              | http://0.0.0.0/",
            "::1                  | http://[::1]/",
            "::1 with port        | http://[::1]:8080/x",
            "fc00::/7             | http://[fc00::1]/",
            "fc00::/7 (fd)        | http://[fd12:3456:789a::1]/",
            "fe80::/10            | http://[fe80::1]/",
            "fe80::/10 end        | http://[febf::1]/",
            "IPv4-mapped loopback | http://[::ffff:127.0.0.1]/"
    })
    void AC4_5_privateLoopbackAndLinkLocalHostsReturn400WithProblemBody(String range, String url) throws Exception {
        expectProblem400(postUrl(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://172.15.255.255/",   // just below 172.16.0.0/12
            "http://172.32.0.1/",       // just above 172.16.0.0/12
            "http://169.253.1.1/",
            "http://8.8.8.8/",
            "http://[2001:4860:4860::8888]/",
            "http://localhost.example.com/",
            "http://notlocalhost/"
    })
    void AC4_5_publicHostsNextToThePrivateRangesAreStillAccepted(String url) throws Exception {
        postUrl(url).andExpect(status().isCreated());
    }
}
