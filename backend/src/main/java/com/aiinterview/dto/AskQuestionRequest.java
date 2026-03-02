package com.aiinterview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AskQuestionRequest {
    
    @NotNull(message = "会话ID不能为空")
    private Long sessionId;
    
    @NotBlank(message = "问题不能为空")
    private String question;
    
    private Long resumeId;
    private Long companyId;
    private String jobTitle;
    private String aiModel = "gpt-4o-mini";
}
