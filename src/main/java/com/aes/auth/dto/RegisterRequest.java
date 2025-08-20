package com.aes.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Tenant ID gerekli")
    private String tenantId;

    @NotBlank(message = "Kullanıcı adı veya email gerekli")
    private String usernameOrEmail; // email varsa email, yoksa username

    @Email(message = "Geçerli bir email giriniz")
    private String email; // opsiyonel

    @NotBlank(message = "Şifre gerekli")
    @Size(min = 6, message = "Şifre en az 6 karakter olmalı")
    private String password;

    @NotBlank(message = "İsim gerekli")
    private String firstName;

    private String lastName; // opsiyonel
    private String username;
    private String phoneNumber;
    private String profileImageUrl;
    private String address;
    private String city;
    private String country;
    private String zipCode;

    private boolean enabled;          // Hesap aktif mi
    private boolean locked;           // Hesap kitlendi mi
    private boolean expired;          // Hesap süresi geçti mi
    private boolean credentialsExpired; // Şifre süresi geçti mi

    private Set<String> roles; // USER, ADMIN vs.

    private String refreshToken; // opsiyonel, sistem atayacaksa boş bırakılabilir
    private Instant refreshTokenExpiry; // opsiyonel

    private Instant createdAt; // opsiyonel, sistem atayacak
    private Instant updatedAt; // opsiyonel, sistem atayacak
}