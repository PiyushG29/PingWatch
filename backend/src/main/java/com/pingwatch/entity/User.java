package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long getId() { return id; }

    @Column(name = "name", length = 255)
    public String name;

    @Column(name = "email", length = 255)
    public String email;

    @Column(name = "password_hash", length = 255)
    public String passwordHash;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    public LocalDateTime updatedAt;

    @OneToMany(mappedBy = "owner", fetch = FetchType.LAZY)
    public java.util.List<Project> ownedProjects = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    public java.util.List<Member> memberships = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "invitedByUser", fetch = FetchType.LAZY)
    public java.util.List<Invite> invitesSent = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "author", fetch = FetchType.LAZY)
    public java.util.List<IncidentUpdate> incidentNotes = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    public java.util.List<AuthSession> sessions = new java.util.ArrayList<>();

}
