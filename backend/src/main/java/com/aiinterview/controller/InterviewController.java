package com.aiinterview.controller;

import com.aiinterview.dto.*;
import com.aiinterview.entity.User;
import com.aiinterview.exception.BusinessException;
import com.aiinterview.repository.UserRepository;
import com.aiinterview.service.AIService;
import com.aiinterview.service.ASRService;
import com.aiinterview.service.InterviewService;
import com.aiinterview.util.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;
    private final ASRService asrService;
    private final AIService aiService;
    private final UserRepository userRepository;

    // ==================== 会话管理 ====================

    @PostMapping("/sessions")
    public ApiResponse<InterviewSessionDTO> createSession(
            @RequestBody CreateSessionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        InterviewSessionDTO session = interviewService.createSession(request, userDetails.getUsername());
        return ApiResponse.success("面试会话已创建", session);
    }

    @PutMapping("/sessions/{id}/complete")
    public ApiResponse<InterviewSessionDTO> completeSession(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Integer duration = body != null && body.get("durationSeconds") != null
                ? ((Number) body.get("durationSeconds")).intValue() : null;
        String notes = body != null ? (String) body.get("notes") : null;
        InterviewSessionDTO session = interviewService.completeSession(id, duration, notes, userDetails.getUsername());
        return ApiResponse.success("面试已结束", session);
    }

    @GetMapping("/sessions")
    public ApiResponse<PageResponse<InterviewSessionDTO>> listSessions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @AuthenticationPrincipal UserDetails userDetails) {
        PageResponse<InterviewSessionDTO> result = interviewService.getSessionList(
                userDetails.getUsername(), page, pageSize);
        return ApiResponse.success(result);
    }

    @GetMapping("/sessions/{id}")
    public ApiResponse<InterviewSessionDTO> sessionDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        InterviewSessionDTO session = interviewService.getSessionDetail(id, userDetails.getUsername());
        return ApiResponse.success(session);
    }

    // ==================== 语音识别 ====================

    @PostMapping("/transcribe")
    public ApiResponse<TranscribeResponse> transcribe(
            @RequestParam("audio") MultipartFile audioFile,
            @RequestParam(value = "language", required = false, defaultValue = "zh") String language,
            @RequestParam(value = "provider", required = false, defaultValue = "openai") String provider,
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = resolveUser(userDetails);
        TranscribeResponse result = asrService.transcribe(audioFile, language, provider, user);
        return ApiResponse.success("识别成功", result);
    }

    // ==================== AI 回答 ====================

    @PostMapping("/ask")
    public ApiResponse<AskQuestionResponse> askQuestion(
            @Valid @RequestBody AskQuestionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        AskQuestionResponse result = interviewService.askQuestion(request, userDetails.getUsername());
        return ApiResponse.success(result);
    }

    @PostMapping(value = "/ask/stream", produces = "text/event-stream")
    public SseEmitter askQuestionStream(
            @Valid @RequestBody AskQuestionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        SseEmitter emitter = new SseEmitter(120_000L); // 2 分钟超时
        
        // 异步执行流式回答
        new Thread(() -> {
            try {
                interviewService.askQuestionStream(request, userDetails.getUsername(), emitter);
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        }).start();
        
        return emitter;
    }

    // ==================== 截图分析 ====================

    @PostMapping("/analyze-screenshot")
    public ApiResponse<Map<String, String>> analyzeScreenshot(
            @RequestParam("image") MultipartFile imageFile,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (imageFile.isEmpty()) {
            return ApiResponse.error(1001, "截图文件不能为空");
        }
        try {
            User user = resolveUser(userDetails);
            String mimeType = imageFile.getContentType() != null ? imageFile.getContentType() : "image/png";
            String extractedText = aiService.analyzeScreenshot(imageFile.getBytes(), mimeType, user);
            return ApiResponse.success("分析成功", Map.of("text", extractedText));
        } catch (Exception e) {
            return ApiResponse.error(4001, "截图分析失败: " + e.getMessage());
        }
    }

    // ==================== 删除会话 ====================

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> deleteSession(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        interviewService.deleteSession(id, userDetails.getUsername());
        return ApiResponse.success("面试记录已删除", null);
    }

    // ==================== 问答反馈 ====================

    @PostMapping("/questions/{id}/feedback")
    public ApiResponse<Void> feedback(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        interviewService.updateQuestionFeedback(id, body.get("feedback"), userDetails.getUsername());
        return ApiResponse.success("反馈已提交", null);
    }

    private User resolveUser(UserDetails userDetails) {
        return userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));
    }
}
