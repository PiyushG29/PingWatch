package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.dto.Forms.MonitorForm;
import com.pingwatch.dto.Views.CheckView;
import com.pingwatch.dto.Views.MonitorRow;
import com.pingwatch.dto.Views.MonitorView;
import com.pingwatch.dto.Views.Paged;
import com.pingwatch.dto.Views.StatPoint;
import com.pingwatch.dto.Views.StatsView;
import com.pingwatch.entity.Monitor;
import com.pingwatch.enums.MonitorStatus;
import com.pingwatch.entity.Project;
import com.pingwatch.repository.CheckResultRepository;
import com.pingwatch.repository.HourlyStatRepository;
import com.pingwatch.repository.MonitorRepository;
import com.pingwatch.repository.ProjectRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class MonitorService {
    private final MonitorRepository monitors;
    private final ProjectRepository projects;
    private final CheckResultRepository checks;
    private final HourlyStatRepository hourlyStats;
    private final AccessService access;
    private final UrlSafetyValidator urls;
    private final int max;

    public MonitorService(MonitorRepository monitors, ProjectRepository projects,
                          CheckResultRepository checks, HourlyStatRepository hourlyStats,
                          AccessService access, UrlSafetyValidator urls,
                          @Value("${pingwatch.max-monitors:20}") int max) {
        this.monitors = monitors;
        this.projects = projects;
        this.checks = checks;
        this.hourlyStats = hourlyStats;
        this.access = access;
        this.urls = urls;
        this.max = max;
    }

    public long project(long id) {
        return monitors.findProjectIdById(id).orElseThrow(ApiError::missing);
    }

    public List<MonitorView> list(long p, long u) {
        access.role(p, u);
        return monitors.findRowsByProjectId(p).stream().map(MonitorRow::toView).toList();
    }

    public MonitorView get(long id, long u) {
        long p = project(id);
        access.role(p, u);
        return monitors.findRowById(id).orElseThrow(ApiError::missing).toView();
    }

    @Transactional
    public void create(long p, long u, MonitorForm f) {
        Project project = projects.findById(p).orElseThrow(ApiError::missing);
        access.edit(p, u);
        if (monitors.countByProject_Id(p) >= max) throw ApiError.conflict("Monitor limit reached");
        urls.validate(f.url());
        Monitor m = new Monitor();
        m.project = project;
        m.name = f.name().trim();
        m.url = f.url();
        m.priority = f.priority();
        m.intervalSeconds = interval(f.priority());
        m.timeoutSeconds = f.timeoutSeconds();
        m.active = true;
        m.status = MonitorStatus.UNKNOWN;
        m.consecutiveFailures = 0;
        m.nextCheckAt = LocalDateTime.now(ZoneOffset.UTC);
        monitors.save(m);
    }

    @Transactional
    public void update(long id, long u, MonitorForm f) {
        access.edit(project(id), u);
        urls.validate(f.url());
        Monitor m = monitors.findById(id).orElseThrow(ApiError::missing);
        m.name = f.name().trim();
        m.url = f.url();
        m.priority = f.priority();
        m.intervalSeconds = interval(f.priority());
        m.timeoutSeconds = f.timeoutSeconds();
        m.nextCheckAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    private int interval(int priority) {
        // Higher priority monitors are checked more often.
        return switch (priority) {
            case 1 -> 60;
            case 2 -> 300;
            case 3 -> 1200;
            default -> throw ApiError.bad("Invalid priority");
        };
    }

    @Transactional
    public void active(long id, long u, boolean active) {
        access.edit(project(id), u);
        Monitor m = monitors.findById(id).orElseThrow(ApiError::missing);
        m.active = active;
        m.nextCheckAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @Transactional
    public void delete(long id, long u) {
        access.edit(project(id), u);
        monitors.deleteByIdDirect(id);
    }

    public Paged<CheckView> checks(long id, long u, int page, int size) {
        access.role(project(id), u);
        size = Math.max(1, Math.min(size, 100));
        page = Math.max(0, page);
        Page<CheckView> result = checks.findByMonitorId(id, PageRequest.of(page, size));
        return new Paged<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public StatsView stats(long id, long u, String range) {
        access.role(project(id), u);
        int hours = switch (range) {
            case "24h" -> 24;
            case "7d" -> 168;
            case "30d" -> 720;
            default -> throw ApiError.bad("Invalid range");
        };
        return stats(id, hours);
    }

    public StatsView stats(long id, int hours) {
        LocalDateTime from = LocalDateTime.now(ZoneOffset.UTC).minusHours(hours);
        List<StatPoint> points = hours == 24
                ? checks.findStatPointsSince(id, from)
                : hourlyStats.findStatPointsSince(id, from);
        long total = 0, failed = 0, weight = 0;
        double sum = 0;
        for (StatPoint x : points) {
            long n = x.totalChecks();
            total += n;
            failed += x.failedChecks();
            if (x.avgResponseMs() != null) {
                sum += x.avgResponseMs() * (double) n;
                weight += n;
            }
        }
        double uptime = total == 0 ? 0 : Math.round(10000.0 * (total - failed) / total) / 100.0;
        long averageMs = weight == 0 ? 0 : Math.round(sum / weight);
        return new StatsView(uptime, averageMs, points);
    }
}
