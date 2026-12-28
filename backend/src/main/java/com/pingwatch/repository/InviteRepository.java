package com.pingwatch.repository;

import com.pingwatch.dto.Views.InviteView;
import com.pingwatch.entity.Invite;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InviteRepository extends JpaRepository<Invite, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invite i where i.tokenHash = :tokenHash")
    Optional<Invite> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Query("""
        select count(i) > 0 from Invite i
        where i.project.id = :projectId and i.email = :email
          and i.acceptedAt is null and i.revokedAt is null and i.expiresAt > :now
        """)
    boolean existsPending(@Param("projectId") long projectId, @Param("email") String email, @Param("now") LocalDateTime now);

    @Query("""
        select new com.pingwatch.dto.Views$InviteView(i.id, i.email, i.role, i.expiresAt)
        from Invite i
        where i.project.id = :projectId
          and i.acceptedAt is null and i.revokedAt is null and i.expiresAt > :now
        """)
    List<InviteView> findPendingByProjectId(@Param("projectId") long projectId, @Param("now") LocalDateTime now);
}
