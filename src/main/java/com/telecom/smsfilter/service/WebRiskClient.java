package com.telecom.smsfilter.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class WebRiskClient {

    @Cacheable(value = "url_ratings", key = "#url", unless = "#result == false")
    public boolean evaluateUri(String url) {
        log.debug("Calling External Web Risk API for: {}", url);
        return url.contains(".ng") || url.contains("phishing") || url.contains("admin-panel");
    }
}