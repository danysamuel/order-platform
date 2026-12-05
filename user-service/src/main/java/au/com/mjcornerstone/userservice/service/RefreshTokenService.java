package au.com.mjcornerstone.userservice.service;

import au.com.mjcornerstone.userservice.entity.RefreshToken;
import au.com.mjcornerstone.userservice.entity.User;
import au.com.mjcornerstone.userservice.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final long refreshExpirationDays;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository,
                               @Value("${jwt.refresh-expiration-days}") long refreshExpirationDays) {
        this.repository = repository;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    /** Creates a new refresh token and returns the raw value (only the hash is stored). */
    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        repository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(hash(raw))
                .expiresAt(Instant.now().plus(refreshExpirationDays, ChronoUnit.DAYS))
                .build());
        return raw;
    }

    /** Validates and consumes a refresh token (one-time use). Returns its user. */
    @Transactional
    public User consume(String raw) {
        RefreshToken token = repository.findByTokenHash(hash(raw))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        repository.delete(token);
        if (token.isExpired()) {
            throw new BadCredentialsException("Refresh token expired");
        }
        return token.getUser();
    }

    @Transactional
    public void revoke(String raw) {
        repository.deleteByTokenHash(hash(raw));
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}