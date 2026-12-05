package au.com.mjcornerstone.userservice.dto;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {}