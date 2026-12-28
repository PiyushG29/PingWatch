package com.pingwatch.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public class Forms {
    public record Register(@NotBlank @Size(max = 100) String name,
                           @Email @NotBlank @Size(max = 255) String email,
                           @Size(min = 8, max = 72) String password) {}
    public record Login(@Email @NotBlank String email, @NotBlank String password) {}
    public record Profile(@NotBlank @Size(max = 100) String name, String currentPassword,
                          @Size(min = 8, max = 72) String password) {}
    public record Name(@NotBlank @Size(max = 120) String name) {}
    public record MonitorForm(@NotBlank @Size(max = 120) String name,
                              @NotBlank @Size(max = 2048) String url,
                              @Min(1) @Max(3) int priority,
                              @Min(30) @Max(3600) int intervalSeconds,
                              @Min(1) @Max(30) int timeoutSeconds) {}
    public record Active(boolean active) {}
    public record InviteForm(@Email @NotBlank @Size(max = 255) String email,
                             @NotBlank String role) {}
    public record RoleForm(@NotBlank String role) {}
    public record Note(@NotBlank @Size(max = 5000) String message) {}
    public record PageForm(@Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") @Size(max = 100) @NotBlank String slug,
                           @NotBlank @Size(max = 150) String title, @NotNull List<Long> monitorIds) {}
}
