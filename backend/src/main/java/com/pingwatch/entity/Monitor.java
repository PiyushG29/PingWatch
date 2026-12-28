package com.pingwatch.entity;

import jakarta.persistence.*;
import com.pingwatch.enums.MonitorStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "monitors")
public class Monitor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long getId() { return id; }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public Project project;

    @Column(name = "name", length = 255)
    public String name;

    @Column(name = "url", length = 2048)
    public String url;

    @Column(name = "priority")
    public Integer priority;

    @Column(name = "interval_seconds")
    public Integer intervalSeconds;

    @Column(name = "timeout_seconds")
    public Integer timeoutSeconds;

    @Column(name = "active")
    public Boolean active;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public MonitorStatus status;

    @Column(name = "consecutive_failures")
    public Integer consecutiveFailures;

    @Column(name = "last_checked_at")
    public LocalDateTime lastCheckedAt;

    @Column(name = "next_check_at")
    public LocalDateTime nextCheckAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    public LocalDateTime updatedAt;

    @OneToMany(mappedBy = "monitor", fetch = FetchType.LAZY)
    public java.util.List<CheckResult> checks = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "monitor", fetch = FetchType.LAZY)
    public java.util.List<HourlyStat> hourlyStats = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "monitor", fetch = FetchType.LAZY)
    public java.util.List<Incident> incidents = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "monitor", fetch = FetchType.LAZY)
    public java.util.List<StatusPageMonitor> statusPageLinks = new java.util.ArrayList<>();

}
