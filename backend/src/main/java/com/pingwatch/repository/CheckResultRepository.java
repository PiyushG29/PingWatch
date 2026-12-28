package com.pingwatch.repository;

import com.pingwatch.dto.Views.CheckView;
import com.pingwatch.dto.Views.StatPoint;
import com.pingwatch.entity.CheckResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface CheckResultRepository extends JpaRepository<CheckResult, Long> {
    @Query("""
        select new com.pingwatch.dto.Views$CheckView(
            c.id, c.statusCode, c.responseMs, c.success, c.errorMessage, c.checkedAt
        )
        from CheckResult c
        where c.monitor.id = :monitorId
        order by c.checkedAt desc, c.id desc
        """)
    Page<CheckView> findByMonitorId(@Param("monitorId") long monitorId, Pageable pageable);

    @Query("""
        select new com.pingwatch.dto.Views$StatPoint(
            c.checkedAt, 1, case when c.success = true then 0 else 1 end, c.responseMs
        )
        from CheckResult c
        where c.monitor.id = :monitorId and c.checkedAt >= :from
        order by c.checkedAt
        """)
    List<StatPoint> findStatPointsSince(@Param("monitorId") long monitorId, @Param("from") LocalDateTime from);

    @Modifying
    @Query("delete from CheckResult c where c.checkedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDateTime cutoff);
}
