package com.pingwatch.controller;

import com.pingwatch.dto.Forms.*;
import com.pingwatch.security.TokenService;
import com.pingwatch.service.AuthService;
import com.pingwatch.service.RefreshSessionService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;
    private final TokenService tokens;
    private final RefreshSessionService sessions;

    public AuthController(AuthService auth, TokenService tokens, RefreshSessionService sessions) {
        this.auth = auth; this.tokens = tokens; this.sessions = sessions;
    }

    private ResponseEntity<?> session(long id, String previousRefresh) {
        sessions.revoke(previousRefresh);
        String refresh = sessions.create(id);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,
            tokens.cookie("pw_access", tokens.create(id), tokens.age(), "/"),
            tokens.cookie("pw_refresh", refresh, sessions.age(), "/api/auth")).body(auth.me(id));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@Valid @RequestBody Register f,
                                      @CookieValue(name = "pw_refresh", required = false) String old) {
        return session(auth.register(f), old);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@Valid @RequestBody Login f,
                                   @CookieValue(name = "pw_refresh", required = false) String old) {
        return session(auth.login(f), old);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<?> logout(@CookieValue(name = "pw_refresh", required = false) String refresh) {
        sessions.revoke(refresh);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,
            tokens.cookie("pw_access", "", 0, "/"),
            tokens.cookie("pw_refresh", "", 0, "/api/auth")).build();
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<?> refresh(@CookieValue(name = "pw_refresh", required = false) String refresh) {
        var rotation = sessions.rotate(refresh);
        if (rotation == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.SET_COOKIE,
                tokens.cookie("pw_access", "", 0, "/"),
                tokens.cookie("pw_refresh", "", 0, "/api/auth"))
                .body(Map.of("message", "Session expired. Sign in again."));
        }
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,
            tokens.cookie("pw_access", tokens.create(rotation.userId()), tokens.age(), "/"),
            tokens.cookie("pw_refresh", rotation.token(), rotation.ageSeconds(), "/api/auth"))
            .body(auth.me(rotation.userId()));
    }

    @GetMapping("/auth/me")
    public Object me(Principal u) { return auth.me(Long.parseLong(u.getName())); }

    @PutMapping("/users/me")
    public Object profile(Principal u, @Valid @RequestBody Profile f) {
        long id = Long.parseLong(u.getName());
        auth.profile(id, f);
        return auth.me(id);
    }

    @DeleteMapping("/users/me")
    public ResponseEntity<?> delete(Principal u) {
        auth.delete(Long.parseLong(u.getName()));
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,
            tokens.cookie("pw_access", "", 0, "/"),
            tokens.cookie("pw_refresh", "", 0, "/api/auth")).build();
    }
}
