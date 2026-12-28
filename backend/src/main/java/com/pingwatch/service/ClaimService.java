package com.pingwatch.service;

import com.pingwatch.dto.Views.ClaimedMonitor;
import com.pingwatch.entity.Monitor;
import com.pingwatch.repository.HourlyStatRepository;
import com.pingwatch.repository.MonitorRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class ClaimService {
    private final MonitorRepository monitors;
    private final HourlyStatRepository hourlyStats;

    public ClaimService(MonitorRepository monitors, HourlyStatRepository hourlyStats) {
        this.monitors = monitors;
        this.hourlyStats = hourlyStats;
    }

    @Transactional
    public List<ClaimedMonitor> take() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        List<Monitor> due = monitors.findDueForUpdate(now, PageRequest.of(0, 50));
        List<ClaimedMonitor> rows = new ArrayList<>(due.size());
        for (Monitor m : due) {
            rows.add(new ClaimedMonitor(m.id, m.url, m.timeoutSeconds));
            m.nextCheckAt = now.plusSeconds(m.intervalSeconds);
        }
        return rows;
    }

    @Transactional
    public void summarize(String mode) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (mode == null) {
            LocalDateTime end = now.truncatedTo(ChronoUnit.HOURS);
            LocalDateTime start = end.minusHours(2);
            hourlyStats.rollupWindow(start, end);
        } else {
            LocalDateTime end = now.minusDays(30).truncatedTo(ChronoUnit.HOURS);
            hourlyStats.rollupBefore(end);
        }
    }
}
