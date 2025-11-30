package com.telecom.smsfilter.integration;

import com.redis.testcontainers.RedisContainer;
import com.telecom.smsfilter.domain.SmsRequest;
import com.telecom.smsfilter.domain.SmsResponse;
import com.telecom.smsfilter.service.WebRiskClient;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.cache.CacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class SmsFilterIntegrationTest {

    @Container
    static RedisContainer redis = new RedisContainer(DockerImageName.parse("redis:alpine"));

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private MeterRegistry meterRegistry;

    @SpyBean
    private WebRiskClient webRiskClient;

    @BeforeEach
    void clearState() {
        if (cacheManager.getCache("url_ratings") != null) {
            Objects.requireNonNull(cacheManager.getCache("url_ratings")).clear();
        }
        meterRegistry.clear();
    }

    @Test
    @DisplayName("E2E: Should cache API results to minimize costs")
    void shouldCachePhishingCheckResult() {
        // Given
        String user = "48500100100";
        String phishingUrl = "http://suspicious-site.ng/login";

        restTemplate.postForEntity("/api/v1/sms", new SmsRequest(user, "SYSTEM", "START"), SmsResponse.class);
        SmsRequest request = new SmsRequest("hacker", user, "Check " + phishingUrl);

        // When
        restTemplate.postForEntity("/api/v1/sms", request, SmsResponse.class);

        // Then
        verify(webRiskClient, times(1)).evaluateUri(phishingUrl);

        // When
        restTemplate.postForEntity("/api/v1/sms", request, SmsResponse.class);

        // Then
        verify(webRiskClient, times(1)).evaluateUri(phishingUrl);
    }

    @Test
    @DisplayName("E2E Resilience: Should fail-open when External API throws exception")
    void shouldFailOpenOnApiError() {
        String user = "48500100200";
        restTemplate.postForEntity("/api/v1/sms", new SmsRequest(user, "SYSTEM", "START"), SmsResponse.class);

        doThrow(new RuntimeException("Google API Timeout"))
                .when(webRiskClient).evaluateUri(anyString());

        SmsRequest request = new SmsRequest("unknown", user, "Check http://google.com");

        ResponseEntity<SmsResponse> response = restTemplate.postForEntity("/api/v1/sms", request, SmsResponse.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody().status()).isEqualTo("FORWARDED");
    }

}