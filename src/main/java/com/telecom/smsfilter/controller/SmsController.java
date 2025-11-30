package com.telecom.smsfilter.controller;

import com.telecom.smsfilter.domain.SmsRequest;
import com.telecom.smsfilter.domain.SmsResponse;
import com.telecom.smsfilter.service.DecisionEngine;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sms")
@RequiredArgsConstructor
public class SmsController {

    private final DecisionEngine decisionEngine;

    @PostMapping
    @Operation(summary = "Ingest SMS", description = "Parses SMS, handles START/STOP commands, and filters phishing.")
    public ResponseEntity<SmsResponse> ingestSms(@RequestBody SmsRequest request) {
        return ResponseEntity.ok(decisionEngine.processSms(request));
    }
}