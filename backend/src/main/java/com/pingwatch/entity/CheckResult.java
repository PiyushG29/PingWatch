package com.pingwatch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "check_results")
public class CheckResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "monitor_id")
    public Monitor monitor;

    @Column(name = "status_code")
    public Integer statusCode;

    @Column(name = "response_ms")
    public Integer responseMs;

    @Column(name = "success")
    public Boolean success;

    @Column(name = "error_message", length = 500)
    public String errorMessage;

    @Column(name = "checked_at")
    public LocalDateTime checkedAt;
}
