package au.com.mjcornerstone.userservice.dto;

import jakarta.validation.constraints.*;

public record CreateUserRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 100) String fullName
) {}