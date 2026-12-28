package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "status_pages")
public class StatusPage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long getId() { return id; }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public Project project;

    @Column(name = "slug", length = 255)
    public String slug;

    @Column(name = "title", length = 255)
    public String title;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    public LocalDateTime updatedAt;

    @OneToMany(mappedBy = "statusPage", fetch = FetchType.LAZY)
    public java.util.List<StatusPageMonitor> monitors = new java.util.ArrayList<>();

}
