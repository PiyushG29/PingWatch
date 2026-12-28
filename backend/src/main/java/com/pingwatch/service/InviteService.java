package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.dto.Views.InviteView;
import com.pingwatch.entity.Invite;
import com.pingwatch.entity.Member;
import com.pingwatch.entity.Project;
import com.pingwatch.enums.Role;
import com.pingwatch.repository.InviteRepository;
import com.pingwatch.repository.MemberRepository;
import com.pingwatch.repository.ProjectRepository;
import com.pingwatch.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Service
public class InviteService {
    private final InviteRepository invites;
    private final ProjectRepository projects;
    private final MemberRepository members;
    private final UserRepository users;
    private final AccessService access;
    private final MailService mail;
    private final String app;

    public InviteService(InviteRepository invites, ProjectRepository projects, MemberRepository members,
                         UserRepository users, AccessService access, MailService mail,
                         @Value("${pingwatch.app-url}") String app) {
        this.invites = invites;
        this.projects = projects;
        this.members = members;
        this.users = users;
        this.access = access;
        this.mail = mail;
        this.app = app;
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    @Transactional
    public void invite(long p, long u, String email, String value) {
        // Keep invite creation serialized per project.
        Project project = projects.findByIdForUpdate(p).orElseThrow(ApiError::missing);
        access.manage(p, u);
        Role r = ProjectService.parseRole(value);
        if (access.role(p, u) == Role.ADMIN && r == Role.ADMIN) throw new ApiError(403, "Cannot invite an admin");
        email = email.trim().toLowerCase(Locale.ROOT);
        if (members.existsByProject_IdAndUser_Email(p, email))
            throw ApiError.conflict("User is already a member");
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (invites.existsPending(p, email, now))
            throw ApiError.conflict("A pending invite already exists");
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        Invite invite = new Invite();
        invite.project = project;
        invite.email = email;
        invite.role = r;
        invite.tokenHash = hash(token);
        invite.invitedByUser = users.getReferenceById(u);
        invite.expiresAt = now.plusHours(48);
        invites.save(invite);
        String to = email;
        afterCommit(() -> mail.send(to, "PingWatch invitation", "Accept your invitation: " + app + "/invite/" + token));
    }

    public List<InviteView> list(long p, long u) {
        access.manage(p, u);
        return invites.findPendingByProjectId(p, LocalDateTime.now(ZoneOffset.UTC));
    }

    @Transactional
    public void revoke(long id, long u) {
        Invite invite = invites.findById(id).orElseThrow(ApiError::missing);
        access.manage(invite.project.getId(), u);
        if (invite.acceptedAt == null && invite.revokedAt == null) invite.revokedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @Transactional
    public void accept(String token, long u) {
        Invite row = invites.findByTokenHashForUpdate(hash(token)).orElseThrow(ApiError::missing);
        long p = row.project.getId();
        String email = users.findById(u).orElseThrow(ApiError::missing).email;
        if (!email.equalsIgnoreCase(row.email)) throw new ApiError(403, "Invite is for another email");
        if (members.existsByProject_IdAndUser_Id(p, u))
            throw ApiError.conflict("Already a member");
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (row.acceptedAt != null || row.revokedAt != null || row.expiresAt.isBefore(now))
            throw ApiError.conflict("Invite has expired or was already used");
        row.acceptedAt = now;
        Member m = new Member();
        m.project = row.project;
        m.user = users.getReferenceById(u);
        m.role = row.role;
        members.save(m);
    }

    public static void afterCommit(Runnable task) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { task.run(); }
        });
    }
}
