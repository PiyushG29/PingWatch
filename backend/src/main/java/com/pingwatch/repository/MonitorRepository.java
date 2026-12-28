package com.pingwatch.repository;

import com.pingwatch.dto.Views.MonitorRow;
import com.pingwatch.entity.Monitor;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {
    @Query("select m.project.id from Monitor m where m.id = :id")
    Optional<Long> findProjectIdById(@Param("id") long id);

    long countByProject_Id(long projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Monitor m where m.id = :id")
    Optional<Monitor> findByIdForUpdate(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Monitor m where m.active = true and m.nextCheckAt <= :now order by m.nextCheckAt")
    List<Monitor> findDueForUpdate(@Param("now") LocalDateTime now, Pageable pageable);

    @Query("""
        select new com.pingwatch.dto.Views$MonitorRow(
            m.id, m.project.id, m.name, m.url, m.priority,
            m.intervalSeconds, m.timeoutSeconds, m.active, m.status,
            m.lastCheckedAt, c.responseMs
        )
        from Monitor m
        left join CheckResult c on c.id = (select max(c2.id) from CheckResult c2 where c2.monitor.id = m.id)
        where m.project.id = :projectId
        order by m.id
        """)
    List<MonitorRow> findRowsByProjectId(@Param("projectId") long projectId);

    @Query("""
        select new com.pingwatch.dto.Views$MonitorRow(
            m.id, m.project.id, m.name, m.url, m.priority,
            m.intervalSeconds, m.timeoutSeconds, m.active, m.status,
            m.lastCheckedAt, c.responseMs
        )
        from Monitor m
        left join CheckResult c on c.id = (select max(c2.id) from CheckResult c2 where c2.monitor.id = m.id)
        where m.id = :id
        """)
    Optional<MonitorRow> findRowById(@Param("id") long id);

    @Modifying
    @Query("delete from Monitor m where m.id = :id")
    int deleteByIdDirect(@Param("id") long id);
}
