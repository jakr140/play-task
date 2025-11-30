package com.telecom.smsfilter.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserPreferenceService {
    private static final String KEY_PREFIX = "user:pref:";
    private static final String ACTIVE = "ACTIVE";

    private final StringRedisTemplate redisTemplate;

    public void enableFilter(String phoneNumber) {
        redisTemplate.opsForValue().set(KEY_PREFIX + phoneNumber, ACTIVE);
    }

    public void disableFilter(String phoneNumber) {
        redisTemplate.delete(KEY_PREFIX + phoneNumber);
    }

    public boolean isFilterActive(String phoneNumber) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + phoneNumber));
    }
}