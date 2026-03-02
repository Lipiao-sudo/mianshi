package com.aiinterview.service;

import com.aiinterview.dto.*;
import com.aiinterview.entity.User;
import com.aiinterview.exception.BusinessException;
import com.aiinterview.repository.UserRepository;
import com.aiinterview.util.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @Transactional
    public UserDTO register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(2001, "用户名已存在");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException(2002, "邮箱已注册");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .build();

        user = userRepository.save(user);
        log.info("用户注册成功: {}", user.getUsername());
        return UserDTO.fromEntity(user);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(2003, "用户名或密码错误"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(2003, "用户名或密码错误");
        }

        if (!user.getIsActive()) {
            throw new BusinessException(1003, "账号已被禁用");
        }

        String token = jwtTokenProvider.generateToken(user.getUsername());
        log.info("用户登录成功: {}", user.getUsername());

        return LoginResponse.of(token, jwtExpiration / 1000, UserDTO.fromEntity(user));
    }

    public UserDTO getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));
        return UserDTO.fromEntity(user);
    }

    @Transactional
    public UserDTO updateProfile(String username, UserDTO request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new BusinessException(2002, "邮箱已被使用");
            }
            user.setEmail(request.getEmail());
        }
        if (request.getPreferredAiModel() != null) {
            user.setPreferredAiModel(request.getPreferredAiModel());
        }
        if (request.getPreferredAsrProvider() != null) {
            user.setPreferredAsrProvider(request.getPreferredAsrProvider());
        }

        updateApiKeyIfChanged(request.getOpenaiApiKey(), user::setOpenaiApiKey);
        updateApiKeyIfChanged(request.getOpenaiBaseUrl(), user::setOpenaiBaseUrl);
        updateApiKeyIfChanged(request.getDeepseekApiKey(), user::setDeepseekApiKey);
        updateApiKeyIfChanged(request.getDeepseekBaseUrl(), user::setDeepseekBaseUrl);
        updateApiKeyIfChanged(request.getGroqApiKey(), user::setGroqApiKey);
        updateApiKeyIfChanged(request.getGroqBaseUrl(), user::setGroqBaseUrl);

        user = userRepository.save(user);
        log.info("用户资料更新: {}", username);
        return UserDTO.fromEntity(user);
    }

    private void updateApiKeyIfChanged(String value, java.util.function.Consumer<String> setter) {
        if (value == null) return;
        if (value.contains("****")) return;
        setter.accept(value.isBlank() ? null : value.trim());
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(2003, "原密码不正确");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("用户修改密码: {}", username);
    }
}
