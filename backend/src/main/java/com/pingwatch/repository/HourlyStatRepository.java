package com.pingwatch.repository;

import com.pingwatch.dto.Views.StatPoint;
import com.pingwatch.entity.HourlyStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface HourlyStatRepository extends JpaRepository<HourlyStat, Long> {
    @Query("""
        select new com.pingwatch.dto.Views$StatPoint(
            h.hourStart, h.totalChecks, h.failedChecks, h.avgResponseMs
        )
        from HourlyStat h
        where h.monitor.id = :monitorId and h.hourStart >= :from
        order by h.hourStart
        """)
    List<StatPoint> findStatPointsSince(@Param("monitorId") long monitorId, @Param("from") LocalDateTime from);

    // Use MySQL for the hourly grouping and upsert.
    @Modifying
    @Query(value = """
        INSERT INTO monitor_hourly_stats(monitor_id, hour_start, total_checks, failed_checks, avg_response_ms)
        SELECT monitor_id, DATE_FORMAT(checked_at, '%Y-%m-%d %H:00:00'), COUNT(*), SUM(NOT success), ROUND(AVG(response_ms))
        FROM check_results
        WHERE checked_at >= :start AND checked_at < :end
        GROUP BY monitor_id, DATE_FORMAT(checked_at, '%Y-%m-%d %H:00:00')
        ON DUPLICATE KEY UPDATE
            total_checks = VALUES(total_checks),
            failed_checks = VALUES(failed_checks),
            avg_response_ms = VALUES(avg_response_ms)
        """, nativeQuery = true)
    int rollupWindow(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Use MySQL for the hourly grouping and upsert.
    @Modifying
    @Query(value = """
        INSERT INTO monitor_hourly_stats(monitor_id, hour_start, total_checks, failed_checks, avg_response_ms)
        SELECT monitor_id, DATE_FORMAT(checked_at, '%Y-%m-%d %H:00:00'), COUNT(*), SUM(NOT success), ROUND(AVG(response_ms))
        FROM check_results
        WHERE checked_at < :end
        GROUP BY monitor_id, DATE_FORMAT(checked_at, '%Y-%m-%d %H:00:00')
        ON DUPLICATE KEY UPDATE
            total_checks = VALUES(total_checks),
            failed_checks = VALUES(failed_checks),
            avg_response_ms = VALUES(avg_response_ms)
        """, nativeQuery = true)
    int rollupBefore(@Param("end") LocalDateTime end);
}
