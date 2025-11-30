package com.telecom.smsfilter.service;

import com.telecom.smsfilter.domain.SmsRequest;
import com.telecom.smsfilter.domain.SmsResponse;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DecisionEngineTest {

    @Mock
    private UserPreferenceService preferenceService;

    @Mock
    private PhishingDetectionService phishingService;

    private SimpleMeterRegistry meterRegistry;
    private DecisionEngine decisionEngine;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        decisionEngine = new DecisionEngine(preferenceService, phishingService, meterRegistry);
    }

    @Test
    @DisplayName("Should increment 'sms.received' metric for every request")
    void shouldIncrementReceivedMetric() {
        // Given
        SmsRequest request = new SmsRequest("111", "222", "Hello");
        when(preferenceService.isFilterActive("222")).thenReturn(false);

        // When
        decisionEngine.processSms(request);

        // Then
        assertThat(meterRegistry.counter("sms.received.total").count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Should reject phishing and increment 'rejected' metric when filter is active")
    void shouldRejectPhishingAndCountMetric() {
        // Given
        SmsRequest request = new SmsRequest("attacker", "victim", "http://evil.ng");
        when(preferenceService.isFilterActive("victim")).thenReturn(true);
        when(phishingService.containsPhishing(anyString())).thenReturn(true);

        // When
        SmsResponse response = decisionEngine.processSms(request);

        // Then
        assertThat(response.status()).isEqualTo("REJECTED");
        assertThat(meterRegistry.counter("sms.rejected.phishing").count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Should forward safe message and increment 'forwarded' metric")
    void shouldForwardSafeMessage() {
        // Given
        SmsRequest request = new SmsRequest("friend", "victim", "http://safe.com");
        when(preferenceService.isFilterActive("victim")).thenReturn(true);
        when(phishingService.containsPhishing(anyString())).thenReturn(false);

        // When
        SmsResponse response = decisionEngine.processSms(request);

        // Then
        assertThat(response.status()).isEqualTo("FORWARDED");
        assertThat(meterRegistry.counter("sms.forwarded.safe").count()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Should handle STOP command and update preferences")
    void shouldHandleStopCommand() {
        // Given
        SmsRequest request = new SmsRequest("user", "SYSTEM", "STOP");

        // When
        decisionEngine.processSms(request);

        // Then
        verify(preferenceService).disableFilter("user");
        assertThat(meterRegistry.counter("sms.received.total").count()).isEqualTo(1.0);
    }
}