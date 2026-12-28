package com.pingwatch.repository;

import com.pingwatch.dto.Views.IncidentUpdateView;
import com.pingwatch.entity.IncidentUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface IncidentUpdateRepository extends JpaRepository<IncidentUpdate, Long> {
    @Query("""
        select new com.pingwatch.dto.Views$IncidentUpdateView(
            n.id, a.id, a.name, n.message, n.createdAt, n.updatedAt
        )
        from IncidentUpdate n left join n.author a
        where n.incident.id = :incidentId
        order by n.id
        """)
    List<IncidentUpdateView> findByIncidentId(@Param("incidentId") long incidentId);

    @Modifying
    @Query("delete from IncidentUpdate n where n.id = :id")
    int deleteByIdDirect(@Param("id") long id);
}
