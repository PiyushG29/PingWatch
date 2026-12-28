package com.pingwatch.controller;

import com.pingwatch.dto.Forms.*;
import com.pingwatch.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import java.security.Principal;
import java.util.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
public class ProjectController {
    private final ProjectService projects;
    private final InviteService invites;
    private final MonitorService monitors;
    private final IncidentService incidents;
    private final StatusService status;
    private final LiveService live;
    private final AccessService access;

    public ProjectController(ProjectService projects, InviteService invites, MonitorService monitors,
                             IncidentService incidents, StatusService status, LiveService live, AccessService access) {
        this.projects = projects; this.invites = invites; this.monitors = monitors;
        this.incidents = incidents; this.status = status; this.live = live; this.access = access;
    }

    private long user(Principal u) { return Long.parseLong(u.getName()); }

    @PostMapping("/projects")
    public Object create(Principal u, @Valid @RequestBody Name f) { return projects.create(user(u), f.name()); }

    @GetMapping("/projects")
    public Object list(Principal u) { return projects.list(user(u)); }

    @GetMapping("/projects/{p}")
    public Object get(Principal u, @PathVariable long p) { return projects.get(p, user(u)); }

    @PutMapping("/projects/{p}")
    public void rename(Principal u, @PathVariable long p, @Valid @RequestBody Name f) { projects.rename(p, user(u), f.name()); }

    @DeleteMapping("/projects/{p}")
    public void delete(Principal u, @PathVariable long p) { projects.delete(p, user(u)); }

    @GetMapping("/projects/{p}/members")
    public Object members(Principal u, @PathVariable long p) { return projects.members(p, user(u)); }

    @PatchMapping("/projects/{p}/members/{id}")
    public void role(Principal u, @PathVariable long p, @PathVariable long id, @Valid @RequestBody RoleForm f) {
        projects.memberRole(p, user(u), id, f.role());
    }

    @DeleteMapping("/projects/{p}/members/{id}")
    public void remove(Principal u, @PathVariable long p, @PathVariable long id) { projects.remove(p, user(u), id); }

    @PostMapping("/projects/{p}/invites")
    public void invite(Principal u, @PathVariable long p, @Valid @RequestBody InviteForm f) { invites.invite(p, user(u), f.email(), f.role()); }

    @GetMapping("/projects/{p}/invites")
    public Object invites(Principal u, @PathVariable long p) { return invites.list(p, user(u)); }

    @DeleteMapping("/invites/{id}")
    public void revoke(Principal u, @PathVariable long id) { invites.revoke(id, user(u)); }

    @PostMapping("/invites/{token}/accept")
    public void accept(Principal u, @PathVariable String token) { invites.accept(token, user(u)); }

    @PostMapping("/projects/{p}/monitors")
    public void addMonitor(Principal u, @PathVariable long p, @Valid @RequestBody MonitorForm f) { monitors.create(p, user(u), f); }

    @GetMapping("/projects/{p}/monitors")
    public Object monitors(Principal u, @PathVariable long p) { return monitors.list(p, user(u)); }

    @GetMapping("/monitors/{id}")
    public Object monitor(Principal u, @PathVariable long id) { return monitors.get(id, user(u)); }

    @PutMapping("/monitors/{id}")
    public void editMonitor(Principal u, @PathVariable long id, @Valid @RequestBody MonitorForm f) { monitors.update(id, user(u), f); }

    @DeleteMapping("/monitors/{id}")
    public void deleteMonitor(Principal u, @PathVariable long id) { monitors.delete(id, user(u)); }

    @PatchMapping("/monitors/{id}/status")
    public void active(Principal u, @PathVariable long id, @RequestBody Active f) { monitors.active(id, user(u), f.active()); }

    @GetMapping("/monitors/{id}/stats")
    public Object stats(Principal u, @PathVariable long id, @RequestParam(defaultValue = "24h") String range) {
        return monitors.stats(id, user(u), range);
    }

    @GetMapping("/monitors/{id}/checks")
    public Object checks(Principal u, @PathVariable long id, @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "20") int size) { return monitors.checks(id, user(u), page, size); }

    @GetMapping("/projects/{p}/incidents")
    public Object incidents(Principal u, @PathVariable long p, @RequestParam(required = false) String status,
                            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return incidents.list(p, user(u), status, page, size);
    }

    @GetMapping("/incidents/{id}")
    public Object incident(Principal u, @PathVariable long id) { return incidents.get(id, user(u)); }

    @PostMapping("/incidents/{id}/updates")
    public void note(Principal u, @PathVariable long id, @Valid @RequestBody Note f) { incidents.add(id, user(u), f.message()); }

    @PutMapping("/incidents/{id}/updates/{n}")
    public void editNote(Principal u, @PathVariable long id, @PathVariable long n, @Valid @RequestBody Note f) {
        incidents.note(id, n, user(u), f.message());
    }

    @DeleteMapping("/incidents/{id}/updates/{n}")
    public void deleteNote(Principal u, @PathVariable long id, @PathVariable long n) { incidents.note(id, n, user(u), null); }

    @GetMapping("/projects/{p}/status-page")
    public Object page(Principal u, @PathVariable long p) { return status.get(p, user(u)); }

    @PutMapping("/projects/{p}/status-page")
    public void savePage(Principal u, @PathVariable long p, @Valid @RequestBody PageForm f) { status.save(p, user(u), f); }

    @DeleteMapping("/projects/{p}/status-page")
    public void deletePage(Principal u, @PathVariable long p) { status.delete(p, user(u)); }

    @GetMapping("/public/status/{slug}")
    public Object publicPage(@PathVariable String slug) { return status.publicPage(slug); }

    @GetMapping("/projects/{p}/dashboard")
    public com.pingwatch.dto.Views.DashboardView dashboard(Principal u, @PathVariable long p) {
        access.role(p, user(u));
        var list = monitors.list(p, user(u));
        long up = list.stream().filter(x -> "UP".equals(x.status())).count();
        long down = list.stream().filter(x -> "DOWN".equals(x.status())).count();
        long paused = list.stream().filter(x -> "PAUSED".equals(x.status())).count();
        double avg = list.stream().filter(x -> x.responseMs() != null)
            .mapToDouble(x -> x.responseMs().doubleValue()).average().orElse(0);
        return new com.pingwatch.dto.Views.DashboardView(
            list.size(), up, down, paused, Math.round(avg),
            list, incidents.list(p, user(u), "ONGOING", 0, 20).items()
        );
    }

    @GetMapping(value = "/projects/{p}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Principal u, @PathVariable long p) { return live.open(p, user(u)); }
}
