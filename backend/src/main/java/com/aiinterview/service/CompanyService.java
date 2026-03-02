package com.aiinterview.service;

import com.aiinterview.dto.CompanyDTO;
import com.aiinterview.dto.CompanyRequest;
import com.aiinterview.entity.Company;
import com.aiinterview.entity.User;
import com.aiinterview.exception.BusinessException;
import com.aiinterview.repository.CompanyRepository;
import com.aiinterview.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    @Transactional
    public CompanyDTO createCompany(CompanyRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Company company = Company.builder()
                .user(user)
                .companyName(request.getCompanyName())
                .companyInfo(request.getCompanyInfo())
                .industry(request.getIndustry())
                .website(request.getWebsite())
                .build();

        company = companyRepository.save(company);
        log.info("公司信息创建: id={}, name={}, userId={}", company.getId(), company.getCompanyName(), user.getId());

        return CompanyDTO.fromEntity(company);
    }

    public List<CompanyDTO> getUserCompanies(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        return companyRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(CompanyDTO::fromEntityBrief)
                .collect(Collectors.toList());
    }

    public CompanyDTO getCompanyDetail(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Company company = companyRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "公司信息不存在"));

        return CompanyDTO.fromEntity(company);
    }

    @Transactional
    public CompanyDTO updateCompany(Long id, CompanyRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Company company = companyRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "公司信息不存在"));

        company.setCompanyName(request.getCompanyName());
        company.setCompanyInfo(request.getCompanyInfo());
        company.setIndustry(request.getIndustry());
        company.setWebsite(request.getWebsite());

        company = companyRepository.save(company);
        log.info("公司信息更新: id={}, userId={}", id, user.getId());

        return CompanyDTO.fromEntity(company);
    }

    @Transactional
    public void deleteCompany(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Company company = companyRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "公司信息不存在"));

        companyRepository.delete(company);
        log.info("公司信息删除: id={}, userId={}", id, user.getId());
    }
}
