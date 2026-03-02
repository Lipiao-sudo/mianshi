package com.aiinterview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CompanyRequest {
    
    @NotBlank(message = "公司名称不能为空")
    @Size(max = 255, message = "公司名称不能超过255个字符")
    private String companyName;
    
    private String companyInfo;
    
    @Size(max = 100, message = "行业不能超过100个字符")
    private String industry;
    
    @Size(max = 255, message = "网站地址不能超过255个字符")
    private String website;
}
