package com.pingwatch.repository;

import com.pingwatch.dto.Views.UserView;
import com.pingwatch.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("select new com.pingwatch.dto.Views$UserView(u.id, u.name, u.email, u.createdAt) from User u where u.id = :id")
    Optional<UserView> findViewById(@Param("id") long id);

    @Modifying
    @Query("delete from User u where u.id = :id")
    int deleteByIdDirect(@Param("id") long id);
}
