package com.aiinterview.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "interview_questions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    @ToString.Exclude
    private InterviewSession session;

    @Column(name = "question_text", columnDefinition = "TEXT", nullable = false)
    private String questionText;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_source", length = 20, columnDefinition = "VARCHAR(20)")
    @Builder.Default
    private QuestionSource questionSource = QuestionSource.recognized;

    @Column(name = "ai_answer_text", columnDefinition = "LONGTEXT")
    private String aiAnswerText;

    @Column(name = "ai_model_used", length = 100)
    private String aiModelUsed;

    @Column(name = "response_time_ms")
    private Integer responseTimeMs;

    @Column(name = "user_feedback", columnDefinition = "TINYINT")
    private Integer userFeedback;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum QuestionSource {
        recognized, manual
    }
}
