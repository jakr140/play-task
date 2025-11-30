package com.telecom.smsfilter.domain;

import jakarta.validation.constraints.NotBlank;

public record SmsRequest(
        @NotBlank String sender,
        @NotBlank String recipient,
        @NotBlank String message
) {}