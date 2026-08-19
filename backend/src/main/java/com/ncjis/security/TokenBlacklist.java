package com.ncjis.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory revocation list backing {@code POST /api/auth/logout}.
 *
 * <p>JWTs are stateless, so a logout can only be honoured by remembering the
 * tokens that must no longer be accepted. Entries are dropped once the token's own
 * expiry has passed, which bounds the map by the number of logouts within one
 * token lifetime.
 *
 * <p>This lives in the JVM heap and therefore does not survive a restart and is not
 * shared across instances. Phase 2 should move it to Redis alongside refresh tokens.
 */
@Component
public class TokenBlacklist {

    private final Map<String, Instant> revokedUntil = new ConcurrentHashMap<>();

    public void revoke(String token, Instant expiresAt) {
        purgeExpired();
        revokedUntil.put(token, expiresAt);
    }

    public boolean isRevoked(String token) {
        Instant expiry = revokedUntil.get(token);
        if (expiry == null) {
            return false;
        }
        if (expiry.isBefore(Instant.now())) {
            revokedUntil.remove(token);
            return false;
        }
        return true;
    }

    public int size() {
        return revokedUntil.size();
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        revokedUntil.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
    }
}
