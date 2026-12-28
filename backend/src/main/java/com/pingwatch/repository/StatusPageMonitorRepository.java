package com.pingwatch.repository;

import com.pingwatch.dto.Views.StatusPageMonitorRow;
import com.pingwatch.entity.StatusPageMonitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface StatusPageMonitorRepository extends JpaRepository<StatusPageMonitor, Long> {
    @Query("select s.monitor.id from StatusPageMonitor s where s.statusPage.id = :statusPageId order by s.displayOrder")
    List<Long> findMonitorIdsByStatusPageId(@Param("statusPageId") long statusPageId);

    @Query("""
        select new com.pingwatch.dto.Views$StatusPageMonitorRow(m.id, m.name, m.active, m.status)
        from StatusPageMonitor s join s.monitor m
        where s.statusPage.id = :statusPageId
        order by s.displayOrder
        """)
    List<StatusPageMonitorRow> findMonitorRowsByStatusPageId(@Param("statusPageId") long statusPageId);

    @Modifying
    @Query("delete from StatusPageMonitor s where s.statusPage.id = :statusPageId")
    int deleteByStatusPageId(@Param("statusPageId") long statusPageId);
}
