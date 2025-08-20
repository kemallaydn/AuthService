package com.aes.auth.service;

import com.aes.auth.dto.AuthResponse;
import com.aes.auth.dto.LoginRequest;
import com.aes.auth.dto.RegisterRequest;
import com.aes.auth.entity.User;
import com.aes.auth.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final JwtProvider jwtProvider;
    private final RedisTemplate<String, String> redisTemplate;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse register(RegisterRequest request) {

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setTenantId(request.getTenantId());

        user = userService.register(request);

        // Token oluştur
        String accessToken = jwtProvider.generateAccessToken(user, request.getTenantId());
        String refreshToken = jwtProvider.generateRefreshToken(user, request.getTenantId());

        redisTemplate.opsForValue().set(
                "refresh:" + request.getTenantId() + ":" + user.getId(),
                refreshToken,
                jwtProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userId(String.valueOf(user.getId()))
                .username(user.getUsername())
                .email(user.getEmail())
                .tenantId(request.getTenantId())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        // tenantId header ile veya default
        String tenantId = null;

        Optional<User> optionalUser;
        String identifier = request.getEmail() != null ? request.getEmail()
                : (request.getUsername() != null ? request.getUsername() : null);

        if (identifier == null) throw new RuntimeException("Email veya username girilmeli");

        optionalUser = null;
        User user = optionalUser.orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        String accessToken = jwtProvider.generateAccessToken(user, tenantId);
        String refreshToken = jwtProvider.generateRefreshToken(user, tenantId);

        redisTemplate.opsForValue().set(
                "refresh:" + tenantId + ":" + user.getId(),
                refreshToken,
                jwtProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userId(String.valueOf(user.getId()))
                .username(user.getUsername())
                .email(user.getEmail())
                .tenantId(tenantId)
                .build();
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtProvider.validateToken(refreshToken)) throw new RuntimeException("Invalid refresh token");

        String tenantId = jwtProvider.getTenantIdFromToken(refreshToken);
        String userId = jwtProvider.getUserIdFromToken(refreshToken);

        User user =null;

        String storedToken = redisTemplate.opsForValue().get("refresh:" + tenantId + ":" + userId);
        if (!refreshToken.equals(storedToken)) throw new RuntimeException("Refresh token mismatch");

        String newAccessToken = jwtProvider.generateAccessToken(user, tenantId);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .userId(String.valueOf(user.getId()))
                .username(user.getUsername())
                .email(user.getEmail())
                .tenantId(tenantId)
                .build();
    }

    public void logout(UUID userId) {
        String tenantId = null;
        redisTemplate.delete("refresh:" + tenantId + ":" + userId);
    }
}