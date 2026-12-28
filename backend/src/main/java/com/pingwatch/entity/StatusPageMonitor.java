package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "status_page_monitors")
public class StatusPageMonitor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "status_page_id")
    public StatusPage statusPage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "monitor_id")
    public Monitor monitor;

    @Column(name = "display_order")
    public Integer displayOrder;
}
