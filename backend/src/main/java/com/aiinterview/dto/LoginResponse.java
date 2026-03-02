package com.aiinterview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String tokenType;
    private long expiresIn;
    private UserDTO user;
    
    public static LoginResponse of(String token, long expiresIn, UserDTO user) {
        return new LoginResponse(token, "Bearer", expiresIn, user);
    }
}
