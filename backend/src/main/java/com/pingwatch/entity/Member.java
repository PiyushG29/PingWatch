package com.pingwatch.entity;

import jakarta.persistence.*;
import com.pingwatch.enums.Role;
import java.time.LocalDateTime;

@Entity
@Table(name = "project_members")
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    public User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    public Role role;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;
}
