package com.pingwatch.repository;

import com.pingwatch.dto.Views.ProjectSummary;
import com.pingwatch.dto.Views.ProjectView;
import com.pingwatch.entity.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    @Query("select count(p) > 0 from Project p where p.owner.id = :ownerId")
    boolean existsByOwnerId(@Param("ownerId") long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Project p where p.id = :id")
    Optional<Project> findByIdForUpdate(@Param("id") long id);

    @Query("""
        select new com.pingwatch.dto.Views$ProjectSummary(
            p.id, p.name, p.owner.id, m.role,
            (select count(x) from Monitor x where x.project.id = p.id and x.active = true and x.status = com.pingwatch.enums.MonitorStatus.UP),
            (select count(x) from Monitor x where x.project.id = p.id and x.active = true and x.status = com.pingwatch.enums.MonitorStatus.DOWN)
        )
        from Project p join p.members m
        where m.user.id = :userId
        order by p.id
        """)
    List<ProjectSummary> findSummariesByUserId(@Param("userId") long userId);

    @Query("""
        select new com.pingwatch.dto.Views$ProjectView(p.id, p.name, p.owner.id, m.role)
        from Project p join p.members m
        where p.id = :projectId and m.user.id = :userId
        """)
    Optional<ProjectView> findViewByIdAndUserId(@Param("projectId") long projectId, @Param("userId") long userId);

    @Modifying
    @Query("update Project p set p.name = :name where p.id = :id")
    int updateName(@Param("id") long id, @Param("name") String name);

    @Modifying
    @Query("delete from Project p where p.id = :id")
    int deleteByIdDirect(@Param("id") long id);
}
