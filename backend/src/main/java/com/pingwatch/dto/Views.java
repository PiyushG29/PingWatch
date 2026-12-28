package com.pingwatch.dto;

import com.pingwatch.enums.IncidentStatus;
import com.pingwatch.enums.MonitorStatus;
import com.pingwatch.enums.Role;
import java.time.LocalDateTime;
import java.util.List;

public final class Views {
    private Views() {}

    public record Paged<T>(List<T> items, long total, int page, int size) {}

    public record UserView(Long id, String name, String email, LocalDateTime createdAt) {}

    public record ProjectView(Long id, String name, Long ownerId, Role role) {}

    public record ProjectSummary(Long id, String name, Long ownerId, Role role, long upCount, long downCount) {}

    public record MemberView(Long userId, String name, String email, Role role) {}

    public record InviteView(Long id, String email, Role role, LocalDateTime expiresAt) {}

    public record MonitorRow(
            Long id,
            Long projectId,
            String name,
            String url,
            Integer priority,
            Integer intervalSeconds,
            Integer timeoutSeconds,
            Boolean active,
            MonitorStatus status,
            LocalDateTime lastCheckedAt,
            Integer responseMs
    ) {
        public MonitorView toView() {
            String effectiveStatus = Boolean.FALSE.equals(active) ? "PAUSED" : status.name();
            return new MonitorView(
                    id, projectId, name, url, priority,
                    intervalSeconds, timeoutSeconds, active,
                    effectiveStatus, lastCheckedAt, responseMs
            );
        }
    }

    public record MonitorView(
            Long id,
            Long projectId,
            String name,
            String url,
            Integer priority,
            Integer intervalSeconds,
            Integer timeoutSeconds,
            Boolean active,
            String status,
            LocalDateTime lastCheckedAt,
            Integer responseMs
    ) {}

    public record ClaimedMonitor(Long id, String url, int timeoutSeconds) {}

    public record CheckView(
            Long id,
            Integer statusCode,
            Integer responseMs,
            Boolean success,
            String errorMessage,
            LocalDateTime checkedAt
    ) {}

    public record StatPoint(
            LocalDateTime atTime,
            Integer totalChecks,
            Integer failedChecks,
            Integer avgResponseMs
    ) {}

    public record StatsView(double uptime, long averageMs, List<StatPoint> points) {}

    public record IncidentView(
            Long id,
            Long monitorId,
            String monitorName,
            IncidentStatus status,
            LocalDateTime startedAt,
            LocalDateTime resolvedAt
    ) {}

    public record IncidentUpdateView(
            Long id,
            Long authorId,
            String authorName,
            String message,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record IncidentDetail(
            Long id,
            Long monitorId,
            String monitorName,
            IncidentStatus status,
            LocalDateTime startedAt,
            LocalDateTime resolvedAt,
            List<IncidentUpdateView> updates
    ) {}

    public record PublicIncidentView(IncidentStatus status, LocalDateTime startedAt, LocalDateTime resolvedAt) {}

    public record StatusPageSummary(Long id, String slug, String title) {}

    public record StatusPageView(Long id, String slug, String title, List<Long> monitorIds) {}

    public record StatusPageMonitorRow(Long id, String name, Boolean active, MonitorStatus status) {}

    public record PublicMonitorView(String name, String status, double uptime, List<PublicIncidentView> incidents) {}

    public record PublicStatusPage(String title, String status, List<PublicMonitorView> monitors) {}

    public record DashboardView(
            int total,
            long up,
            long down,
            long paused,
            long averageMs,
            List<MonitorView> monitors,
            List<IncidentView> incidents
    ) {}

    public record RefreshTokenRef(Long id, Long sessionId, Long userId) {}
}
