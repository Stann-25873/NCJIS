package com.ncjis.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds the {@code jwt.*} keys of application.properties.
 *
 * @param secret     HMAC-SHA signing key; must be at least 32 bytes for HS256
 * @param expiration token lifetime in milliseconds
 * @param issuer     value written to, and required in, the {@code iss} claim
 */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String secret, long expiration, String issuer) {
}
