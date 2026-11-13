package com.prayer.demo.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LoginRequestDTO {
    @jakarta.validation.constraints.NotBlank
    private String username;

    @jakarta.validation.constraints.NotBlank
    private String password;
}
