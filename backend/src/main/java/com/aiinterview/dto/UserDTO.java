package com.aiinterview.dto;

import com.aiinterview.entity.User;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserDTO {
    private Long id;
    private String username;
    private String email;
    private String fullName;
    private String avatarUrl;
    private String preferredAiModel;
    private String preferredAsrProvider;
    private String openaiApiKey;
    private String openaiBaseUrl;
    private String deepseekApiKey;
    private String deepseekBaseUrl;
    private String groqApiKey;
    private String groqBaseUrl;
    private LocalDateTime createdAt;
    
    public static UserDTO fromEntity(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setAvatarUrl(user.getAvatarUrl());
        dto.setPreferredAiModel(user.getPreferredAiModel());
        dto.setPreferredAsrProvider(user.getPreferredAsrProvider());
        dto.setOpenaiApiKey(maskKey(user.getOpenaiApiKey()));
        dto.setOpenaiBaseUrl(user.getOpenaiBaseUrl());
        dto.setDeepseekApiKey(maskKey(user.getDeepseekApiKey()));
        dto.setDeepseekBaseUrl(user.getDeepseekBaseUrl());
        dto.setGroqApiKey(maskKey(user.getGroqApiKey()));
        dto.setGroqBaseUrl(user.getGroqBaseUrl());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    private static String maskKey(String key) {
        if (key == null || key.isBlank()) return null;
        if (key.length() <= 8) return "****";
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }
}
