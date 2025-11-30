package com.telecom.smsfilter.domain;

public record SmsResponse(
        String status,
        String reason
) {}