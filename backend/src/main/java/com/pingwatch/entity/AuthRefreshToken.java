package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "auth_refresh_tokens")
public class AuthRefreshToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    public AuthSession session;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", length = 64, columnDefinition = "CHAR(64)") public String tokenHash;
    @Column(name = "expires_at") public LocalDateTime expiresAt;
    @Column(name = "used_at") public LocalDateTime usedAt;
    @Column(name = "revoked_at") public LocalDateTime revokedAt;
    @Column(name = "created_at", insertable = false, updatable = false) public LocalDateTime createdAt;
}
