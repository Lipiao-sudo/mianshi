package com.aiinterview.controller;

import com.aiinterview.dto.CompanyDTO;
import com.aiinterview.dto.CompanyRequest;
import com.aiinterview.service.CompanyService;
import com.aiinterview.util.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    @PostMapping
    public ApiResponse<CompanyDTO> create(@Valid @RequestBody CompanyRequest request,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        CompanyDTO company = companyService.createCompany(request, userDetails.getUsername());
        return ApiResponse.success("创建成功", company);
    }

    @GetMapping
    public ApiResponse<List<CompanyDTO>> list(@AuthenticationPrincipal UserDetails userDetails) {
        List<CompanyDTO> list = companyService.getUserCompanies(userDetails.getUsername());
        return ApiResponse.success(list);
    }

    @GetMapping("/{id}")
    public ApiResponse<CompanyDTO> detail(@PathVariable Long id,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        CompanyDTO company = companyService.getCompanyDetail(id, userDetails.getUsername());
        return ApiResponse.success(company);
    }

    @PutMapping("/{id}")
    public ApiResponse<CompanyDTO> update(@PathVariable Long id,
                                           @Valid @RequestBody CompanyRequest request,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        CompanyDTO company = companyService.updateCompany(id, request, userDetails.getUsername());
        return ApiResponse.success("更新成功", company);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @AuthenticationPrincipal UserDetails userDetails) {
        companyService.deleteCompany(id, userDetails.getUsername());
        return ApiResponse.success("删除成功", null);
    }
}
