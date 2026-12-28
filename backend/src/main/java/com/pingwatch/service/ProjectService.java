package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.dto.Views.MemberView;
import com.pingwatch.dto.Views.ProjectSummary;
import com.pingwatch.dto.Views.ProjectView;
import com.pingwatch.entity.Member;
import com.pingwatch.entity.Project;
import com.pingwatch.enums.Role;
import com.pingwatch.repository.MemberRepository;
import com.pingwatch.repository.ProjectRepository;
import com.pingwatch.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProjectService {
    private final ProjectRepository projects;
    private final MemberRepository members;
    private final UserRepository users;
    private final AccessService access;

    public ProjectService(ProjectRepository projects, MemberRepository members,
                          UserRepository users, AccessService access) {
        this.projects = projects;
        this.members = members;
        this.users = users;
        this.access = access;
    }

    @Transactional
    public ProjectView create(long u, String name) {
        Project project = new Project();
        project.name = name.trim();
        project.owner = users.findById(u).orElseThrow(ApiError::missing);
        project = projects.save(project);
        Member member = new Member();
        member.project = project;
        member.user = project.owner;
        member.role = Role.OWNER;
        members.save(member);
        return new ProjectView(project.id, project.name, project.owner.getId(), Role.OWNER);
    }

    public List<ProjectSummary> list(long u) {
        return projects.findSummariesByUserId(u);
    }

    public ProjectView get(long p, long u) {
        access.role(p, u);
        return projects.findViewByIdAndUserId(p, u).orElseThrow(ApiError::missing);
    }

    @Transactional
    public void rename(long p, long u, String name) {
        access.manage(p, u);
        projects.updateName(p, name.trim());
    }

    @Transactional
    public void delete(long p, long u) {
        access.need(p, u, Role.OWNER);
        projects.deleteByIdDirect(p);
    }

    public List<MemberView> members(long p, long u) {
        access.role(p, u);
        return members.findMembersByProjectId(p);
    }

    @Transactional
    public void memberRole(long p, long u, long target, String value) {
        Role actor = access.role(p, u);
        Role old = access.role(p, target);
        Role next = parseRole(value);
        if (old == Role.OWNER || (actor != Role.OWNER && (actor != Role.ADMIN || old == Role.ADMIN || next == Role.ADMIN)))
            throw new ApiError(403, "Cannot change this role");
        members.updateRole(p, target, next);
    }

    @Transactional
    public void remove(long p, long u, long target) {
        Role actor = access.role(p, u);
        Role old = access.role(p, target);
        if (old == Role.OWNER || (u != target && actor != Role.OWNER && (actor != Role.ADMIN || old == Role.ADMIN)))
            throw new ApiError(403, "Cannot remove this member");
        members.deleteByProjectIdAndUserId(p, target);
    }

    public static Role parseRole(String s) {
        try {
            Role r = Role.valueOf(s);
            if (r == Role.OWNER) throw ApiError.bad("Owner cannot be assigned");
            return r;
        } catch (IllegalArgumentException e) { throw ApiError.bad("Invalid role"); }
    }
}
