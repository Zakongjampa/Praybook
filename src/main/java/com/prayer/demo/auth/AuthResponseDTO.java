package com.prayer.demo.auth;

import com.prayer.demo.user.UserResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponseDTO {
    private String tokenType;
    private String accessToken;
    private String refreshToken;
    private String role;
    private long expiresIn;
    private UserResponseDTO user;
}
