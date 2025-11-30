package com.telecom.smsfilter.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class PhishingDetectionService {

    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+");
    private final WebRiskClient webRiskClient;

    public boolean containsPhishing(String message) {
        List<String> urls = extractUrls(message);
        if (urls.isEmpty()) {
            return false;
        }

        try {
            return urls.stream().anyMatch(webRiskClient::evaluateUri);
        } catch (Exception e) {
            log.error("External Phishing API failed for message: {}. Allowing generic traffic.", message);
            return false;
        }
    }

    private List<String> extractUrls(String text) {
        List<String> urls = new ArrayList<>();
        Matcher matcher = URL_PATTERN.matcher(text);
        while (matcher.find()) {
            urls.add(matcher.group());
        }
        return urls;
    }
}