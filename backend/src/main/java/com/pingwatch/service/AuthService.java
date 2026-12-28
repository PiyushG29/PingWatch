package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.dto.Forms.*;
import com.pingwatch.dto.Views.UserView;
import com.pingwatch.entity.User;
import com.pingwatch.repository.ProjectRepository;
import com.pingwatch.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final ProjectRepository projects;
    private final BCryptPasswordEncoder pw;
    private final RefreshSessionService sessions;

    public AuthService(UserRepository users, ProjectRepository projects,
                       BCryptPasswordEncoder pw, RefreshSessionService sessions) {
        this.users = users;
        this.projects = projects;
        this.pw = pw;
        this.sessions = sessions;
    }

    @Transactional
    public long register(Register f) {
        if (f.password() == null || f.password().isBlank()) throw ApiError.bad("Password is required");
        String email = f.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email))
            throw ApiError.conflict("Email is already registered");
        User user = new User();
        user.name = f.name().trim();
        user.email = email;
        user.passwordHash = pw.encode(f.password());
        return users.save(user).id;
    }

    public long login(Login f) {
        var user = users.findByEmail(f.email().trim().toLowerCase(Locale.ROOT));
        if (user.isEmpty() || !pw.matches(f.password(), user.get().passwordHash))
            throw new ApiError(401, "Invalid email or password");
        return user.get().id;
    }

    public UserView me(long id) {
        return users.findViewById(id).orElseThrow(ApiError::missing);
    }

    @Transactional
    public void profile(long id, Profile f) {
        User user = users.findById(id).orElseThrow(ApiError::missing);
        boolean hasCurrent = f.currentPassword() != null && !f.currentPassword().isBlank();
        boolean hasNew = f.password() != null && !f.password().isBlank();
        if (hasCurrent != hasNew)
            throw ApiError.bad(hasCurrent ? "Enter a new password" : "Enter your current password");
        if (hasNew) {
            if (!pw.matches(f.currentPassword(), user.passwordHash))
                throw ApiError.bad("Current password is incorrect");
            user.passwordHash = pw.encode(f.password());
            sessions.revokeAll(id);
        }
        user.name = f.name().trim();
    }

    @Transactional
    public void delete(long id) {
        if (projects.existsByOwnerId(id))
            throw ApiError.conflict("Delete your owned projects before deleting your account");
        users.deleteByIdDirect(id);
    }
}
