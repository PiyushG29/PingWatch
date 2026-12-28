package com.pingwatch.repository;

import com.pingwatch.dto.Views.StatusPageSummary;
import com.pingwatch.entity.StatusPage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface StatusPageRepository extends JpaRepository<StatusPage, Long> {
    @Query("""
        select new com.pingwatch.dto.Views$StatusPageSummary(s.id, s.slug, s.title)
        from StatusPage s
        where s.project.id = :projectId
        """)
    Optional<StatusPageSummary> findSummaryByProjectId(@Param("projectId") long projectId);

    @Query("""
        select new com.pingwatch.dto.Views$StatusPageSummary(s.id, s.slug, s.title)
        from StatusPage s
        where s.slug = :slug
        """)
    Optional<StatusPageSummary> findSummaryBySlug(@Param("slug") String slug);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StatusPage s where s.project.id = :projectId")
    Optional<StatusPage> findByProjectIdForUpdate(@Param("projectId") long projectId);

    @Modifying
    @Query("delete from StatusPage s where s.project.id = :projectId")
    int deleteByProjectId(@Param("projectId") long projectId);
}
