package com.aes.auth.dto;

import lombok.Data;

@Data
public class LoginRequest {
    private String identifier;
    private String password;
    private String username;
    private String email;

}
