package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.entity.CheckResult;
import com.pingwatch.entity.Incident;
import com.pingwatch.enums.IncidentStatus;
import com.pingwatch.entity.Monitor;
import com.pingwatch.enums.MonitorStatus;
import com.pingwatch.enums.Role;
import com.pingwatch.repository.CheckResultRepository;
import com.pingwatch.repository.IncidentRepository;
import com.pingwatch.repository.MemberRepository;
import com.pingwatch.repository.MonitorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Service
public class CheckService {
    private final MonitorRepository monitors;
    private final CheckResultRepository checks;
    private final IncidentRepository incidents;
    private final MemberRepository members;
    private final MailService mail;
    private final LiveService live;

    public CheckService(MonitorRepository monitors, CheckResultRepository checks,
                        IncidentRepository incidents, MemberRepository members,
                        MailService mail, LiveService live) {
        this.monitors = monitors;
        this.checks = checks;
        this.incidents = incidents;
        this.members = members;
        this.mail = mail;
        this.live = live;
    }

    @Transactional
    public void record(long id, CheckClient.Result r) {
        Monitor m = monitors.findByIdForUpdate(id).orElseThrow(ApiError::missing);
        if (!Boolean.TRUE.equals(m.active)) return;
        long p = m.project.getId();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        CheckResult check = new CheckResult();
        check.monitor = m;
        check.statusCode = r.code();
        check.responseMs = r.ms();
        check.success = r.success();
        check.errorMessage = r.error();
        check.checkedAt = now;
        checks.save(check);

        int fails = r.success() ? 0 : m.consecutiveFailures + 1;
        MonitorStatus status = m.status;
        String event = null;
        if (r.success() && status != MonitorStatus.UP) {
            if (status == MonitorStatus.DOWN) {
                incidents.resolveOngoingByMonitorId(id, IncidentStatus.ONGOING, IncidentStatus.RESOLVED, now);
                event = "incident-resolved";
            }
            status = MonitorStatus.UP;
        } else if (!r.success() && fails >= 3 && status != MonitorStatus.DOWN) {
            status = MonitorStatus.DOWN;
            Incident incident = new Incident();
            incident.monitor = m;
            incident.status = IncidentStatus.ONGOING;
            incident.startedAt = now;
            incidents.save(incident);
            event = "incident-opened";
        }
        m.status = status;
        m.consecutiveFailures = fails;
        m.lastCheckedAt = now;

        var data = Map.of(
                "monitorId", id,
                "status", status.name(),
                "success", r.success(),
                "responseMs", r.ms(),
                "checkedAt", now.toString() + "Z"
        );
        String type = event;
        List<String> emails = type == null
                ? List.of()
                : members.findEmailsByProjectIdAndRoleIn(p, List.of(Role.OWNER, Role.ADMIN));
        InviteService.afterCommit(() -> {
            live.send(p, "check", data);
            if (type != null) {
                live.send(p, type, data);
                String label = type.equals("incident-opened") ? "DOWN" : "RECOVERED";
                emails.forEach(to -> mail.send(to, "PingWatch " + label, m.name + " is " + label));
            }
        });
    }
}
