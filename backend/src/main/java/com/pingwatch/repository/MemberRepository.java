package com.pingwatch.repository;

import com.pingwatch.dto.Views.MemberView;
import com.pingwatch.entity.Member;
import com.pingwatch.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    @Query("select m.role from Member m where m.project.id = :project and m.user.id = :user")
    Optional<Role> findRole(@Param("project") long project, @Param("user") long user);

    boolean existsByProject_IdAndUser_Id(long projectId, long userId);

    boolean existsByProject_IdAndUser_Email(long projectId, String email);

    @Query("""
        select new com.pingwatch.dto.Views$MemberView(u.id, u.name, u.email, m.role)
        from Member m join m.user u
        where m.project.id = :projectId
        order by m.id
        """)
    List<MemberView> findMembersByProjectId(@Param("projectId") long projectId);

    @Query("select m.user.email from Member m where m.project.id = :projectId and m.role in :roles")
    List<String> findEmailsByProjectIdAndRoleIn(@Param("projectId") long projectId, @Param("roles") Collection<Role> roles);

    @Modifying
    @Query("update Member m set m.role = :role where m.project.id = :projectId and m.user.id = :userId")
    int updateRole(@Param("projectId") long projectId, @Param("userId") long userId, @Param("role") Role role);

    @Modifying
    @Query("delete from Member m where m.project.id = :projectId and m.user.id = :userId")
    int deleteByProjectIdAndUserId(@Param("projectId") long projectId, @Param("userId") long userId);
}
