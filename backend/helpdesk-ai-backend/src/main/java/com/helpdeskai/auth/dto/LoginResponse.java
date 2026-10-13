package com.helpdeskai.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String tipo;
    private long expiraEnSegundos;
    private String refreshToken;
    private String email;
    private String rol;
}
