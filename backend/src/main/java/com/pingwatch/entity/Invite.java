package com.pingwatch.entity;

import jakarta.persistence.*;
import com.pingwatch.enums.Role;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "invites")
public class Invite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public Project project;

    @Column(name = "email", length = 255)
    public String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    public Role role;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", length = 64, columnDefinition = "CHAR(64)")
    public String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by")
    public User invitedByUser;

    @Column(name = "expires_at")
    public LocalDateTime expiresAt;

    @Column(name = "accepted_at")
    public LocalDateTime acceptedAt;

    @Column(name = "revoked_at")
    public LocalDateTime revokedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;
}
