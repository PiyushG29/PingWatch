package com.pingwatch.repository;

import com.pingwatch.dto.Views.IncidentView;
import com.pingwatch.dto.Views.PublicIncidentView;
import com.pingwatch.entity.Incident;
import com.pingwatch.enums.IncidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    @Query("select i.monitor.project.id from Incident i where i.id = :id")
    Optional<Long> findProjectIdById(@Param("id") long id);

    @Query(value = """
        select new com.pingwatch.dto.Views$IncidentView(
            i.id, m.id, m.name, i.status, i.startedAt, i.resolvedAt
        )
        from Incident i join i.monitor m
        where m.project.id = :projectId and (:status is null or i.status = :status)
        order by i.startedAt desc, i.id desc
        """,
        countQuery = """
        select count(i)
        from Incident i join i.monitor m
        where m.project.id = :projectId and (:status is null or i.status = :status)
        """)
    Page<IncidentView> findByProjectIdAndStatus(
            @Param("projectId") long projectId,
            @Param("status") IncidentStatus status,
            Pageable pageable);

    @Query("""
        select new com.pingwatch.dto.Views$IncidentView(
            i.id, m.id, m.name, i.status, i.startedAt, i.resolvedAt
        )
        from Incident i join i.monitor m
        where i.id = :id
        """)
    Optional<IncidentView> findViewById(@Param("id") long id);

    @Query("""
        select new com.pingwatch.dto.Views$PublicIncidentView(i.status, i.startedAt, i.resolvedAt)
        from Incident i
        where i.monitor.id = :monitorId
        order by i.startedAt desc
        """)
    List<PublicIncidentView> findRecentByMonitorId(@Param("monitorId") long monitorId, Pageable pageable);

    @Modifying
    @Query("""
        update Incident i
        set i.status = :resolved, i.resolvedAt = :resolvedAt
        where i.monitor.id = :monitorId and i.status = :ongoing
        """)
    int resolveOngoingByMonitorId(
            @Param("monitorId") long monitorId,
            @Param("ongoing") IncidentStatus ongoing,
            @Param("resolved") IncidentStatus resolved,
            @Param("resolvedAt") LocalDateTime resolvedAt);
}
