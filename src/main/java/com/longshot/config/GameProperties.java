package com.longshot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;

/** Game rules from application.properties (prefix {@code longshot}). */
@ConfigurationProperties(prefix = "longshot")
public record GameProperties(Integer promptsPerDay, Integer secondsPerPrompt, Long graceMillis, LocalDate launchDate) {

    public GameProperties {
        if (promptsPerDay == null) promptsPerDay = 7;
        if (secondsPerPrompt == null) secondsPerPrompt = 25;
        if (graceMillis == null) graceMillis = 1500L;
        if (launchDate == null) launchDate = LocalDate.of(2026, 12, 1);
    }

    public long limitMillis() { return secondsPerPrompt * 1000L; }
}
