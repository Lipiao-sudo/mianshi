package com.aiinterview.dto;

import com.aiinterview.entity.Resume;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ResumeDTO {
    private Long id;
    private String fileName;
    private Long fileSize;
    private String parsedContent;
    private Boolean isDefault;
    private LocalDateTime createdAt;
    
    public static ResumeDTO fromEntity(Resume resume) {
        ResumeDTO dto = new ResumeDTO();
        dto.setId(resume.getId());
        dto.setFileName(resume.getFileName());
        dto.setFileSize(resume.getFileSize());
        dto.setParsedContent(resume.getParsedContent());
        dto.setIsDefault(resume.getIsDefault());
        dto.setCreatedAt(resume.getCreatedAt());
        return dto;
    }
    
    public static ResumeDTO fromEntityWithoutContent(Resume resume) {
        ResumeDTO dto = new ResumeDTO();
        dto.setId(resume.getId());
        dto.setFileName(resume.getFileName());
        dto.setFileSize(resume.getFileSize());
        dto.setIsDefault(resume.getIsDefault());
        dto.setCreatedAt(resume.getCreatedAt());
        return dto;
    }
}
