package com.example.eduplatform.dto;

import com.example.eduplatform.domain.Profile;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UserDtos {

    private UserDtos() {
    }

    public record ProfileData(
            @Size(max = 4000) String bio,
            @Size(max = 500) String avatarUrl,
            @Size(max = 50) String phone) {

        public static ProfileData from(Profile p) {
            return p == null ? null : new ProfileData(p.getBio(), p.getAvatarUrl(), p.getPhone());
        }
    }

    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 200) String email,
            @NotNull Role role,
            @Valid ProfileData profile) {
    }

    public record UpdateRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 200) String email,
            @NotNull Role role) {
    }

    public record Response(Long id, String name, String email, Role role, ProfileData profile) {

        public static Response from(User u) {
            return new Response(u.getId(), u.getName(), u.getEmail(), u.getRole(), ProfileData.from(u.getProfile()));
        }
    }
}
