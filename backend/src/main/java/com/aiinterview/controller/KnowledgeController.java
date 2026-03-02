package com.aiinterview.controller;

import com.aiinterview.dto.KnowledgeItemDTO;
import com.aiinterview.dto.PageResponse;
import com.aiinterview.service.KnowledgeService;
import com.aiinterview.util.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @PostMapping
    public ApiResponse<KnowledgeItemDTO> addToKnowledge(
            @RequestBody Map<String, Long> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long questionId = body.get("questionId");
        if (questionId == null) {
            return ApiResponse.error(1001, "questionId 不能为空");
        }
        KnowledgeItemDTO item = knowledgeService.addToKnowledge(questionId, userDetails.getUsername());
        return ApiResponse.success("收藏成功", item);
    }

    @PostMapping("/batch")
    public ApiResponse<List<KnowledgeItemDTO>> batchAdd(
            @RequestBody Map<String, List<Long>> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        List<Long> questionIds = body.get("questionIds");
        if (questionIds == null || questionIds.isEmpty()) {
            return ApiResponse.error(1001, "questionIds 不能为空");
        }
        List<KnowledgeItemDTO> items = knowledgeService.batchAddToKnowledge(questionIds, userDetails.getUsername());
        return ApiResponse.success("批量收藏成功", items);
    }

    @GetMapping
    public ApiResponse<PageResponse<KnowledgeItemDTO>> getList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @AuthenticationPrincipal UserDetails userDetails) {
        PageResponse<KnowledgeItemDTO> result = knowledgeService.getKnowledgeList(
                userDetails.getUsername(), page, pageSize);
        return ApiResponse.success(result);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        knowledgeService.removeFromKnowledge(id, userDetails.getUsername());
        return ApiResponse.success("删除成功", null);
    }
}
