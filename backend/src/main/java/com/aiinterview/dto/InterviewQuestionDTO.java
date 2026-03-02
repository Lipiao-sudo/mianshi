package com.aiinterview.dto;

import com.aiinterview.entity.InterviewQuestion;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InterviewQuestionDTO {
    private Long id;
    private Long sessionId;
    private String questionText;
    private String questionSource;
    private String aiAnswerText;
    private String aiModelUsed;
    private Integer responseTimeMs;
    private Integer userFeedback;
    private LocalDateTime createdAt;
    
    public static InterviewQuestionDTO fromEntity(InterviewQuestion question) {
        InterviewQuestionDTO dto = new InterviewQuestionDTO();
        dto.setId(question.getId());
        dto.setSessionId(question.getSession().getId());
        dto.setQuestionText(question.getQuestionText());
        dto.setQuestionSource(question.getQuestionSource().name().toLowerCase());
        dto.setAiAnswerText(question.getAiAnswerText());
        dto.setAiModelUsed(question.getAiModelUsed());
        dto.setResponseTimeMs(question.getResponseTimeMs());
        dto.setUserFeedback(question.getUserFeedback());
        dto.setCreatedAt(question.getCreatedAt());
        return dto;
    }
}
