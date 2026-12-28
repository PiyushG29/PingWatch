package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import com.pingwatch.enums.Role;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AccessService {
    private final com.pingwatch.repository.MemberRepository members;

    public AccessService(com.pingwatch.repository.MemberRepository members) { this.members = members; }

    public Role role(long project, long user) {
        return members.findRole(project, user).orElseThrow(ApiError::missing);
    }

    public void need(long project, long user, Role... allowed) {
        Role r = role(project, user);
        if (Arrays.stream(allowed).noneMatch(x -> x == r)) throw new ApiError(403, "Permission denied");
    }

    public void edit(long p, long u) { need(p, u, Role.OWNER, Role.ADMIN, Role.EDITOR); }
    public void manage(long p, long u) { need(p, u, Role.OWNER, Role.ADMIN); }
}
