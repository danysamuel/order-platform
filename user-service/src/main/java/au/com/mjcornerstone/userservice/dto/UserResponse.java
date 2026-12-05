package au.com.mjcornerstone.userservice.dto;

import au.com.mjcornerstone.userservice.entity.User;
import java.time.Instant;

public record UserResponse(Long id, String email, String fullName, String role, Instant createdAt) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getCreatedAt());
    }
}