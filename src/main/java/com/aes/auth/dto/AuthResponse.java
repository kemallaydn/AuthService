package com.aes.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private Long expiresIn; // saniye cinsinden expiration süresi
    private String tokenType;
    private String token;
    private String userId;
    private String username;
    private String email;
    private String tenantId;
}