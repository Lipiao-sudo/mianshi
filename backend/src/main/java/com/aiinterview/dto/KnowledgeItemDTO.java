package com.aiinterview.dto;

import com.aiinterview.entity.KnowledgeItem;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeItemDTO {
    private Long id;
    private Long questionId;
    private Long sessionId;
    private String questionText;
    private String answerText;
    private String sessionNumber;
    private Integer questionIndex;
    private String notes;
    private LocalDateTime createdAt;

    public static KnowledgeItemDTO fromEntity(KnowledgeItem item) {
        KnowledgeItemDTO dto = new KnowledgeItemDTO();
        dto.setId(item.getId());
        dto.setQuestionId(item.getQuestion() != null ? item.getQuestion().getId() : null);
        dto.setSessionId(item.getSession() != null ? item.getSession().getId() : null);
        dto.setQuestionText(item.getQuestionText());
        dto.setAnswerText(item.getAnswerText());
        dto.setSessionNumber(item.getSessionNumber());
        dto.setQuestionIndex(item.getQuestionIndex());
        dto.setNotes(item.getNotes());
        dto.setCreatedAt(item.getCreatedAt());
        return dto;
    }
}
