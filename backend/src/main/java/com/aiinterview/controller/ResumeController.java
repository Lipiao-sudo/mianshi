package com.aiinterview.controller;

import com.aiinterview.dto.ResumeDTO;
import com.aiinterview.service.ResumeService;
import com.aiinterview.util.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/upload")
    public ApiResponse<ResumeDTO> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "isDefault", defaultValue = "false") Boolean isDefault,
            @AuthenticationPrincipal UserDetails userDetails) {
        ResumeDTO resume = resumeService.uploadResume(file, isDefault, userDetails.getUsername());
        return ApiResponse.success("上传成功", resume);
    }

    @GetMapping
    public ApiResponse<List<ResumeDTO>> list(@AuthenticationPrincipal UserDetails userDetails) {
        List<ResumeDTO> list = resumeService.getUserResumes(userDetails.getUsername());
        return ApiResponse.success(list);
    }

    @GetMapping("/{id}")
    public ApiResponse<ResumeDTO> detail(@PathVariable Long id,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        ResumeDTO resume = resumeService.getResumeDetail(id, userDetails.getUsername());
        return ApiResponse.success(resume);
    }

    @PutMapping("/{id}/default")
    public ApiResponse<Void> setDefault(@PathVariable Long id,
                                         @AuthenticationPrincipal UserDetails userDetails) {
        resumeService.setDefault(id, userDetails.getUsername());
        return ApiResponse.success("已设为默认简历", null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @AuthenticationPrincipal UserDetails userDetails) {
        resumeService.deleteResume(id, userDetails.getUsername());
        return ApiResponse.success("删除成功", null);
    }
}
