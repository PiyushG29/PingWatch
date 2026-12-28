package com.pingwatch.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class TokenService {
    private final SecretKey key;
    private final int minutes;
    private final boolean secure;

    public TokenService(@Value("${pingwatch.jwt-secret}") String secret, @Value("${pingwatch.jwt-minutes:15}") int minutes,
                        @Value("${pingwatch.secure-cookie}") boolean secure) {
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.minutes = minutes;
        this.secure = secure;
    }
    public String create(long id) {
        // The access token is short lived; refresh sessions handle longer logins.
        return Jwts.builder().subject(Long.toString(id)).issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + minutes * 60000L)).signWith(key).compact();
    }

    public long read(String token) {
        return Long.parseLong(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject());
    }
    public String cookie(String name, String token, int age, String path) {
        return name + "=" + token + "; Path=" + path + "; HttpOnly; SameSite=Lax; Max-Age=" + age + (secure ? "; Secure" : "");
    }

    public int age() { return minutes * 60; }
}
