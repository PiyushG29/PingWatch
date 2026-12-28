package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.entity.AuthRefreshToken;
import com.pingwatch.entity.AuthSession;
import com.pingwatch.repository.AuthRefreshTokenRepository;
import com.pingwatch.repository.AuthSessionRepository;
import com.pingwatch.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;

@Service
public class RefreshSessionService {
    private final AuthSessionRepository sessions;
    private final AuthRefreshTokenRepository tokens;
    private final UserRepository users;
    private final int days;
    private final SecureRandom random = new SecureRandom();

    public RefreshSessionService(AuthSessionRepository sessions, AuthRefreshTokenRepository tokens,
                                 UserRepository users, @Value("${pingwatch.refresh-days:30}") int days) {
        this.sessions = sessions;
        this.tokens = tokens;
        this.users = users;
        this.days = days;
    }

    @Transactional
    public String create(long userId) {
        LocalDateTime expires = LocalDateTime.now(ZoneOffset.UTC).plusDays(days);
        AuthSession session = new AuthSession();
        session.user = users.findById(userId).orElseThrow(ApiError::missing);
        session.expiresAt = expires;
        session = sessions.save(session);
        String token = token();
        addToken(session, token, expires);
        return token;
    }

    @Transactional
    public Rotation rotate(String oldToken) {
        if (oldToken == null || oldToken.isBlank()) return null;
        var refOpt = tokens.findRefByTokenHash(hash(oldToken));
        if (refOpt.isEmpty()) return null;
        var ref = refOpt.get();
        AuthSession session = sessions.findByIdForUpdate(ref.sessionId()).orElse(null);
        AuthRefreshToken current = tokens.findByIdForUpdate(ref.id()).orElse(null);
        if (session == null || current == null) return null;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (current.usedAt != null || current.revokedAt != null) {
            revokeSession(ref.sessionId(), now);
            return null;
        }
        if (session.revokedAt != null || session.expiresAt.isBefore(now) || current.expiresAt.isBefore(now)) {
            revokeSession(ref.sessionId(), now);
            return null;
        }
        current.usedAt = now;
        String next = token();
        addToken(session, next, session.expiresAt);
        int age = (int) Math.max(0, Duration.between(now, session.expiresAt).getSeconds());
        return new Rotation(ref.userId(), next, age);
    }

    @Transactional
    public void revoke(String token) {
        if (token == null || token.isBlank()) return;
        tokens.findRefByTokenHash(hash(token))
                .ifPresent(ref -> revokeSession(ref.sessionId(), LocalDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional
    public void revokeAll(long userId) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        sessions.revokeAllByUserId(userId, now);
        tokens.revokeAllByUserId(userId, now);
    }

    public int age() { return days * 24 * 60 * 60; }

    private void revokeSession(long id, LocalDateTime now) {
        sessions.revokeById(id, now);
        tokens.revokeBySessionId(id, now);
    }

    private void addToken(AuthSession session, String token, LocalDateTime expires) {
        AuthRefreshToken row = new AuthRefreshToken();
        row.session = session;
        row.tokenHash = hash(token);
        row.expiresAt = expires;
        tokens.save(row);
    }

    private String token() {
        byte[] b = new byte[32];
        random.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    public record Rotation(long userId, String token, int ageSeconds) {}
}
