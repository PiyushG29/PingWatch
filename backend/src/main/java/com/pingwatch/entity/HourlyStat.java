package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "monitor_hourly_stats")
public class HourlyStat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "monitor_id")
    public Monitor monitor;

    @Column(name = "hour_start")
    public LocalDateTime hourStart;

    @Column(name = "total_checks")
    public Integer totalChecks;

    @Column(name = "failed_checks")
    public Integer failedChecks;

    @Column(name = "avg_response_ms")
    public Integer avgResponseMs;
}
