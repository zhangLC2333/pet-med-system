package com.petmed.service;

import com.petmed.entity.AccountRole;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class AuthTokenService {

    public record Principal(Integer userId, String username, AccountRole role) {
    }

    private record Session(Principal principal, Instant expiresAt) {
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration ttl = Duration.ofDays(7);

    public String issueToken(Principal principal) {
        Instant expiresAt = Instant.now().plus(ttl);
        String token = generateToken();
        sessions.put(token, new Session(principal, expiresAt));
        return token;
    }

    public Optional<Principal> findPrincipal(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        Session session = sessions.get(token);
        if (session == null) {
            return Optional.empty();
        }
        if (session.expiresAt().isBefore(Instant.now())) {
            sessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(session.principal());
    }

    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        sessions.remove(token);
    }

    public void revokeAllForUserId(Integer userId) {
        if (userId == null) {
            return;
        }
        sessions.entrySet().removeIf(entry -> entry.getValue().principal().userId().equals(userId));
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
