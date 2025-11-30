package com.telecom.smsfilter.service;

import com.telecom.smsfilter.domain.SmsRequest;
import com.telecom.smsfilter.domain.SmsResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

@Service
public class DecisionEngine {

    private static final String CMD_START = "START";
    private static final String CMD_STOP = "STOP";
    private static final String STATUS_ACCEPTED = "ACCEPTED";
    private static final String STATUS_FORWARDED = "FORWARDED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String REASON_ACTIVATED = "Service activated";
    private static final String REASON_DEACTIVATED = "Service deactivated";
    private static final String REASON_FILTER_DISABLED = "User filter disabled";
    private static final String REASON_PHISHING_DETECTED = "Phishing content detected";
    private static final String REASON_CLEAN = "Message clean";

    private final UserPreferenceService preferenceService;
    private final PhishingDetectionService phishingService;
    private final Counter smsReceivedCounter;
    private final Counter phishingRejectedCounter;
    private final Counter spamForwardedCounter;

    public DecisionEngine(UserPreferenceService preferenceService,
                          PhishingDetectionService phishingService,
                          MeterRegistry registry) {
        this.preferenceService = preferenceService;
        this.phishingService = phishingService;

        this.smsReceivedCounter = registry.counter("sms.received.total");
        this.phishingRejectedCounter = registry.counter("sms.rejected.phishing");
        this.spamForwardedCounter = registry.counter("sms.forwarded.safe");
    }

    public SmsResponse processSms(SmsRequest request) {
        smsReceivedCounter.increment();
        String msg = request.message().trim();

        if (CMD_START.equalsIgnoreCase(msg)) {
            preferenceService.enableFilter(request.sender());
            return new SmsResponse(STATUS_ACCEPTED, REASON_ACTIVATED);
        }
        if (CMD_STOP.equalsIgnoreCase(msg)) {
            preferenceService.disableFilter(request.sender());
            return new SmsResponse(STATUS_ACCEPTED, REASON_DEACTIVATED);
        }

        if (!preferenceService.isFilterActive(request.recipient())) {
            spamForwardedCounter.increment();
            return new SmsResponse(STATUS_FORWARDED, REASON_FILTER_DISABLED);
        }

        if (phishingService.containsPhishing(msg)) {
            phishingRejectedCounter.increment();
            return new SmsResponse(STATUS_REJECTED, REASON_PHISHING_DETECTED);
        }

        spamForwardedCounter.increment();
        return new SmsResponse(STATUS_FORWARDED, REASON_CLEAN);
    }
}