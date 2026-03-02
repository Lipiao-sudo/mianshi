package com.aiinterview.dto;

import com.aiinterview.entity.InterviewSession;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class InterviewSessionDTO {
    private Long id;
    private Long resumeId;
    private Long companyId;
    private String companyName;
    private String jobTitle;
    private String jobDescription;
    private String aiModel;
    private String asrProvider;
    private String sessionStatus;
    private Integer durationSeconds;
    private String notes;
    private Integer questionCount;
    private List<InterviewQuestionDTO> questions;
    private LocalDateTime createdAt;
    
    public static InterviewSessionDTO fromEntity(InterviewSession session) {
        InterviewSessionDTO dto = new InterviewSessionDTO();
        dto.setId(session.getId());
        dto.setResumeId(session.getResume() != null ? session.getResume().getId() : null);
        dto.setCompanyId(session.getCompany() != null ? session.getCompany().getId() : null);
        dto.setCompanyName(session.getCompany() != null ? session.getCompany().getCompanyName() : null);
        dto.setJobTitle(session.getJobTitle());
        dto.setJobDescription(session.getJobDescription());
        dto.setAiModel(session.getAiModel());
        dto.setAsrProvider(session.getAsrProvider());
        dto.setSessionStatus(session.getSessionStatus().name().toLowerCase());
        dto.setDurationSeconds(session.getDurationSeconds());
        dto.setNotes(session.getNotes());
        dto.setCreatedAt(session.getCreatedAt());
        return dto;
    }
    
    public static InterviewSessionDTO fromEntityBrief(InterviewSession session) {
        InterviewSessionDTO dto = new InterviewSessionDTO();
        dto.setId(session.getId());
        dto.setCompanyName(session.getCompany() != null ? session.getCompany().getCompanyName() : null);
        dto.setJobTitle(session.getJobTitle());
        dto.setSessionStatus(session.getSessionStatus().name().toLowerCase());
        dto.setDurationSeconds(session.getDurationSeconds());
        dto.setCreatedAt(session.getCreatedAt());
        return dto;
    }
    
    public static InterviewSessionDTO fromEntityWithQuestions(InterviewSession session) {
        InterviewSessionDTO dto = fromEntity(session);
        if (session.getQuestions() != null) {
            dto.setQuestionCount(session.getQuestions().size());
            dto.setQuestions(session.getQuestions().stream()
                    .map(InterviewQuestionDTO::fromEntity)
                    .collect(Collectors.toList()));
        }
        return dto;
    }
}
