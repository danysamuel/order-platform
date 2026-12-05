package au.com.mjcornerstone.userservice.service;

import au.com.mjcornerstone.userservice.dto.LoginRequest;
import au.com.mjcornerstone.userservice.dto.TokenResponse;
import au.com.mjcornerstone.userservice.entity.User;
import au.com.mjcornerstone.userservice.repository.UserRepository;
import au.com.mjcornerstone.userservice.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public TokenResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.email().toLowerCase().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return issueTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        User user = refreshTokenService.consume(refreshToken);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private TokenResponse issueTokens(User user) {
        return new TokenResponse(
                jwtService.generateToken(user),
                refreshTokenService.create(user),
                "Bearer",
                jwtService.getExpirationSeconds());
    }
}