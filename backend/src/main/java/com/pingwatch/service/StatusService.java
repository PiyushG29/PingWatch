package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.dto.Forms.PageForm;
import com.pingwatch.dto.Views.PublicMonitorView;
import com.pingwatch.dto.Views.PublicStatusPage;
import com.pingwatch.dto.Views.StatusPageMonitorRow;
import com.pingwatch.dto.Views.StatusPageSummary;
import com.pingwatch.dto.Views.StatusPageView;
import com.pingwatch.entity.StatusPage;
import com.pingwatch.entity.StatusPageMonitor;
import com.pingwatch.repository.IncidentRepository;
import com.pingwatch.repository.MonitorRepository;
import com.pingwatch.repository.ProjectRepository;
import com.pingwatch.repository.StatusPageMonitorRepository;
import com.pingwatch.repository.StatusPageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Service
public class StatusService {
    private final StatusPageRepository statusPages;
    private final StatusPageMonitorRepository statusPageMonitors;
    private final ProjectRepository projects;
    private final MonitorRepository monitorRepo;
    private final IncidentRepository incidents;
    private final AccessService access;
    private final MonitorService monitors;

    public StatusService(StatusPageRepository statusPages, StatusPageMonitorRepository statusPageMonitors,
                         ProjectRepository projects, MonitorRepository monitorRepo,
                         IncidentRepository incidents, AccessService access, MonitorService monitors) {
        this.statusPages = statusPages;
        this.statusPageMonitors = statusPageMonitors;
        this.projects = projects;
        this.monitorRepo = monitorRepo;
        this.incidents = incidents;
        this.access = access;
        this.monitors = monitors;
    }

    public StatusPageView get(long p, long u) {
        access.role(p, u);
        StatusPageSummary page = statusPages.findSummaryByProjectId(p).orElseThrow(ApiError::missing);
        List<Long> monitorIds = statusPageMonitors.findMonitorIdsByStatusPageId(page.id());
        return new StatusPageView(page.id(), page.slug(), page.title(), monitorIds);
    }

    @Transactional
    public void save(long p, long u, PageForm f) {
        access.manage(p, u);
        if (new HashSet<>(f.monitorIds()).size() != f.monitorIds().size()) throw ApiError.bad("Duplicate monitor");
        for (Long id : f.monitorIds())
            if (id == null || monitors.project(id) != p) throw ApiError.bad("Monitor belongs to another project");
        StatusPage page = statusPages.findByProjectIdForUpdate(p).orElseGet(() -> {
            StatusPage created = new StatusPage();
            created.project = projects.getReferenceById(p);
            return created;
        });
        if (page.id != null) {
            statusPageMonitors.deleteByStatusPageId(page.id);
        }
        page.slug = f.slug();
        page.title = f.title();
        page = statusPages.save(page);
        for (int i = 0; i < f.monitorIds().size(); i++) {
            StatusPageMonitor link = new StatusPageMonitor();
            link.statusPage = page;
            link.monitor = monitorRepo.getReferenceById(f.monitorIds().get(i));
            link.displayOrder = i;
            statusPageMonitors.save(link);
        }
    }

    @Transactional
    public void delete(long p, long u) {
        access.manage(p, u);
        statusPages.deleteByProjectId(p);
    }

    public PublicStatusPage publicPage(String slug) {
        StatusPageSummary page = statusPages.findSummaryBySlug(slug).orElseThrow(ApiError::missing);
        List<StatusPageMonitorRow> rows = statusPageMonitors.findMonitorRowsByStatusPageId(page.id());
        List<PublicMonitorView> out = new ArrayList<>(rows.size());
        boolean down = false;
        for (StatusPageMonitorRow row : rows) {
            String status = Boolean.FALSE.equals(row.active()) ? "PAUSED" : row.status().name();
            down |= "DOWN".equals(status);
            double uptime = monitors.stats(row.id(), 720).uptime();
            var recent = incidents.findRecentByMonitorId(row.id(), PageRequest.of(0, 5));
            out.add(new PublicMonitorView(row.name(), status, uptime, recent));
        }
        String overall = down ? "DOWN" : rows.isEmpty() ? "UNKNOWN" : "OPERATIONAL";
        return new PublicStatusPage(page.title(), overall, out);
    }
}
