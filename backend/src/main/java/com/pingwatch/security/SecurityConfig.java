package com.pingwatch.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.*;

@Configuration
public class SecurityConfig {
    @Bean
    BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, TokenService tokens, ObjectMapper json,
                              @Value("${pingwatch.app-url}") String origin) throws Exception {
        var filter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                String method = req.getMethod();
                String from = req.getHeader("Origin");
                String same = req.getScheme() + "://" + req.getServerName();
                if (req.getServerPort() != 80 && req.getServerPort() != 443) same += ":" + req.getServerPort();
                if (!Set.of("GET", "HEAD", "OPTIONS").contains(method) && from != null && !origin.equals(from) && !same.equals(from)) {
                    error(json, res, req, 403, "Origin is not allowed");
                    return;
                }
                if (req.getCookies() != null) {
                    for (Cookie c : req.getCookies()) {
                        if (!c.getName().equals("pw_access")) continue;
                        try {
                            String id = Long.toString(tokens.read(c.getValue()));
                            SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(id, null, List.of()));
                        } catch (RuntimeException ignored) {
                            // Ignore an expired access cookie.
                        }
                    }
                }
                chain.doFilter(req, res);
            }
        };
        return http.csrf(c -> c.disable()).cors(c -> c.configurationSource(cors(origin)))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/refresh",
                "/api/public/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> error(json, res, req, 401, "Sign in required")))
            .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class).build();
    }

    private static void error(ObjectMapper json, HttpServletResponse res, HttpServletRequest req, int status, String msg)
            throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        json.writeValue(res.getOutputStream(), Map.of("timestamp", Instant.now().toString(), "status", status,
            "error", status == 401 ? "Unauthorized" : "Forbidden", "message", msg,
            "path", req.getRequestURI(), "fieldErrors", List.of()));
    }

    @Bean
    CorsConfigurationSource cors(@Value("${pingwatch.app-url}") String origin) {
        var c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(origin));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Content-Type"));
        c.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", c);
        return source;
    }
}
