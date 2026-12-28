package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auth_sessions")
public class AuthSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long getId() { return id; }
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    public User user;
    @Column(name = "expires_at") public LocalDateTime expiresAt;
    @Column(name = "revoked_at") public LocalDateTime revokedAt;
    @Column(name = "created_at", insertable = false, updatable = false) public LocalDateTime createdAt;

    @OneToMany(mappedBy = "session", fetch = FetchType.LAZY)
    public java.util.List<AuthRefreshToken> refreshTokens = new java.util.ArrayList<>();

}
