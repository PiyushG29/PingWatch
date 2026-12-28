package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "projects")
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long getId() { return id; }

    @Column(name = "name", length = 255)
    public String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    public User owner;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    public LocalDateTime updatedAt;

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY)
    public java.util.List<Member> members = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY)
    public java.util.List<Invite> invites = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY)
    public java.util.List<Monitor> monitors = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY)
    public java.util.List<StatusPage> statusPages = new java.util.ArrayList<>();

}
