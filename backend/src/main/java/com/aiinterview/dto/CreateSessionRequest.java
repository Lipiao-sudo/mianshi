package com.aiinterview.dto;

import lombok.Data;

@Data
public class CreateSessionRequest {
    private Long resumeId;
    private Long companyId;
    private String jobTitle;
    private String jobDescription;
    private String aiModel = "gpt-4o-mini";
    private String asrProvider = "openai";
}
