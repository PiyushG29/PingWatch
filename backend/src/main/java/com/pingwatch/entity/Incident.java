package com.pingwatch.entity;

import jakarta.persistence.*;
import com.pingwatch.enums.IncidentStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "incidents")
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long getId() { return id; }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "monitor_id")
    public Monitor monitor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public IncidentStatus status;

    @Column(name = "started_at")
    public LocalDateTime startedAt;

    @Column(name = "resolved_at")
    public LocalDateTime resolvedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    public LocalDateTime createdAt;

    @OneToMany(mappedBy = "incident", fetch = FetchType.LAZY)
    public java.util.List<IncidentUpdate> updates = new java.util.ArrayList<>();

}
