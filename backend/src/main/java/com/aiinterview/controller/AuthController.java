package com.aiinterview.controller;

import com.aiinterview.dto.*;
import com.aiinterview.service.AuthService;
import com.aiinterview.util.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse<UserDTO> register(@Valid @RequestBody RegisterRequest request) {
        UserDTO user = authService.register(request);
        return ApiResponse.success("注册成功", user);
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ApiResponse.success("登录成功", response);
    }

    @GetMapping("/me")
    public ApiResponse<UserDTO> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        UserDTO user = authService.getCurrentUser(userDetails.getUsername());
        return ApiResponse.success(user);
    }

    @PutMapping("/profile")
    public ApiResponse<UserDTO> updateProfile(@AuthenticationPrincipal UserDetails userDetails,
                                               @RequestBody UserDTO request) {
        UserDTO user = authService.updateProfile(userDetails.getUsername(), request);
        return ApiResponse.success("更新成功", user);
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                             @RequestBody Map<String, String> request) {
        authService.changePassword(
                userDetails.getUsername(),
                request.get("oldPassword"),
                request.get("newPassword"));
        return ApiResponse.success("密码修改成功", null);
    }
}
