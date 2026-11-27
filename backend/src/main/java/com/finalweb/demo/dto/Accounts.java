package com.finalweb.demo.dto;

import com.finalweb.demo.entity.Role;
import jakarta.validation.constraints.*;

public final class Accounts {
    private Accounts() {}

    public record Registration(@NotBlank @Size(max = 100) String name,
                               @NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Size(min = 8, max = 72) String password,
                               @NotNull Role role) {}
    public record Login(@NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(max = 72) String password) {}
    public record GoogleRegistration(@NotNull Role role) {}
    public record Rename(@NotBlank @Size(max = 100) String name) {}
    public record Location(@Size(max = 200) String label, Double latitude, Double longitude) {}
    public record Profile(Long id, String name, String email, Role role, Location location) {}
}
