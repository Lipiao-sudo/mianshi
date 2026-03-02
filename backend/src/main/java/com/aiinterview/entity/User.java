package com.aiinterview.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", length = 100)
    private String fullName;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "preferred_ai_model", length = 50)
    @Builder.Default
    private String preferredAiModel = "gpt-4o-mini";

    @Column(name = "preferred_asr_provider", length = 50)
    @Builder.Default
    private String preferredAsrProvider = "openai";

    @Column(name = "openai_api_key")
    private String openaiApiKey;

    @Column(name = "openai_base_url")
    private String openaiBaseUrl;

    @Column(name = "deepseek_api_key")
    private String deepseekApiKey;

    @Column(name = "deepseek_base_url")
    private String deepseekBaseUrl;

    @Column(name = "groq_api_key")
    private String groqApiKey;

    @Column(name = "groq_base_url")
    private String groqBaseUrl;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
