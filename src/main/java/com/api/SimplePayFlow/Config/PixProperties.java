package com.api.SimplePayFlow.Config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.pix")
public record PixProperties(
        String key,
        String merchantName,
        String merchantCity,
        Duration expiration) {
}