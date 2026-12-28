package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.dto.Views.IncidentDetail;
import com.pingwatch.dto.Views.IncidentView;
import com.pingwatch.dto.Views.Paged;
import com.pingwatch.enums.IncidentStatus;
import com.pingwatch.entity.IncidentUpdate;
import com.pingwatch.enums.Role;
import com.pingwatch.repository.IncidentRepository;
import com.pingwatch.repository.IncidentUpdateRepository;
import com.pingwatch.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;
import java.util.Set;

@Service
public class IncidentService {
    private final IncidentRepository incidents;
    private final IncidentUpdateRepository incidentUpdates;
    private final UserRepository users;
    private final AccessService access;

    public IncidentService(IncidentRepository incidents, IncidentUpdateRepository incidentUpdates,
                           UserRepository users, AccessService access) {
        this.incidents = incidents;
        this.incidentUpdates = incidentUpdates;
        this.users = users;
        this.access = access;
    }

    public Paged<IncidentView> list(long p, long u, String status, int page, int size) {
        access.role(p, u);
        if (status != null && !status.isBlank() && !Set.of("ONGOING", "RESOLVED").contains(status))
            throw ApiError.bad("Invalid status");
        size = Math.max(1, Math.min(100, size));
        page = Math.max(0, page);
        IncidentStatus s = status == null || status.isBlank() ? null : IncidentStatus.valueOf(status);
        Page<IncidentView> result = incidents.findByProjectIdAndStatus(p, s, PageRequest.of(page, size));
        return new Paged<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public long project(long id) {
        return incidents.findProjectIdById(id).orElseThrow(ApiError::missing);
    }

    public IncidentDetail get(long id, long u) {
        access.role(project(id), u);
        IncidentView view = incidents.findViewById(id).orElseThrow(ApiError::missing);
        var updates = incidentUpdates.findByIncidentId(id);
        return new IncidentDetail(
                view.id(), view.monitorId(), view.monitorName(),
                view.status(), view.startedAt(), view.resolvedAt(), updates
        );
    }

    @Transactional
    public void add(long id, long u, String msg) {
        access.edit(project(id), u);
        IncidentUpdate n = new IncidentUpdate();
        n.incident = incidents.findById(id).orElseThrow(ApiError::missing);
        n.author = users.findById(u).orElseThrow(ApiError::missing);
        n.message = msg;
        incidentUpdates.save(n);
    }

    @Transactional
    public void note(long id, long note, long u, String msg) {
        long p = project(id);
        access.edit(p, u);
        IncidentUpdate n = incidentUpdates.findById(note).orElseThrow(ApiError::missing);
        if (!Objects.equals(n.incident.getId(), id)) throw ApiError.missing();
        Long authorId = n.author == null ? null : n.author.getId();
        boolean own = Objects.equals(authorId, u);
        if (!own && (msg != null || !Set.of(Role.OWNER, Role.ADMIN).contains(access.role(p, u))))
            throw new ApiError(403, "Cannot change this note");
        if (msg == null) incidentUpdates.deleteByIdDirect(note);
        else n.message = msg;
    }
}
