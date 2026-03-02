package com.aiinterview.dto;

import com.aiinterview.entity.Company;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CompanyDTO {
    private Long id;
    private String companyName;
    private String companyInfo;
    private String industry;
    private String website;
    private LocalDateTime createdAt;
    
    public static CompanyDTO fromEntity(Company company) {
        CompanyDTO dto = new CompanyDTO();
        dto.setId(company.getId());
        dto.setCompanyName(company.getCompanyName());
        dto.setCompanyInfo(company.getCompanyInfo());
        dto.setIndustry(company.getIndustry());
        dto.setWebsite(company.getWebsite());
        dto.setCreatedAt(company.getCreatedAt());
        return dto;
    }
    
    public static CompanyDTO fromEntityBrief(Company company) {
        CompanyDTO dto = new CompanyDTO();
        dto.setId(company.getId());
        dto.setCompanyName(company.getCompanyName());
        dto.setIndustry(company.getIndustry());
        dto.setCreatedAt(company.getCreatedAt());
        return dto;
    }
}
