package com.koda.kodadesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@Validated
@ConfigurationProperties(prefix = "kodadesk.jwt")
public record JwtProperties(
		@NotBlank String issuer,
		@NotBlank String audience,
		@Positive long expirationSeconds,
		@NotBlank(message = "Environment variable JWT_SECRET_BASE64 wajib diset") String secretBase64) {
}