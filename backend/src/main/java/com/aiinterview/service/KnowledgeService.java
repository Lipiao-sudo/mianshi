package com.aiinterview.service;

import com.aiinterview.dto.KnowledgeItemDTO;
import com.aiinterview.dto.PageResponse;
import com.aiinterview.entity.*;
import com.aiinterview.exception.BusinessException;
import com.aiinterview.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class KnowledgeService {

    private final KnowledgeItemRepository knowledgeItemRepository;
    private final InterviewQuestionRepository questionRepository;
    private final InterviewSessionRepository sessionRepository;
    private final UserRepository userRepository;

    @Transactional
    public KnowledgeItemDTO addToKnowledge(Long questionId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        // 检查是否已收藏
        if (knowledgeItemRepository.existsByUserIdAndQuestionId(user.getId(), questionId)) {
            throw new BusinessException(2001, "该问题已收藏到知识库");
        }

        InterviewQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new BusinessException(1004, "问答记录不存在"));

        // 验证该问题属于当前用户
        InterviewSession session = question.getSession();
        if (!session.getUser().getId().equals(user.getId())) {
            throw new BusinessException(1003, "无权操作");
        }

        // 计算该问题在面试中的序号
        List<InterviewQuestion> sessionQuestions = questionRepository.findBySessionIdOrderByCreatedAtAsc(session.getId());
        int questionIndex = 1;
        for (int i = 0; i < sessionQuestions.size(); i++) {
            if (sessionQuestions.get(i).getId().equals(questionId)) {
                questionIndex = i + 1;
                break;
            }
        }

        // 生成面试编号
        String sessionNumber = generateSessionNumber(session, user.getId());

        KnowledgeItem item = KnowledgeItem.builder()
                .user(user)
                .question(question)
                .session(session)
                .questionText(question.getQuestionText())
                .answerText(question.getAiAnswerText())
                .sessionNumber(sessionNumber)
                .questionIndex(questionIndex)
                .build();

        item = knowledgeItemRepository.save(item);
        log.info("知识库收藏: id={}, questionId={}, sessionNumber={}", item.getId(), questionId, sessionNumber);

        return KnowledgeItemDTO.fromEntity(item);
    }

    @Transactional
    public List<KnowledgeItemDTO> batchAddToKnowledge(List<Long> questionIds, String username) {
        List<KnowledgeItemDTO> results = new ArrayList<>();
        for (Long questionId : questionIds) {
            try {
                results.add(addToKnowledge(questionId, username));
            } catch (BusinessException e) {
                // 跳过已收藏或无权限的
                log.debug("批量收藏跳过 questionId={}: {}", questionId, e.getMessage());
            }
        }
        return results;
    }

    @Transactional
    public void removeFromKnowledge(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        KnowledgeItem item = knowledgeItemRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "知识库条目不存在"));

        knowledgeItemRepository.delete(item);
        log.info("知识库删除: id={}", id);
    }

    public PageResponse<KnowledgeItemDTO> getKnowledgeList(String username, int page, int pageSize) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Pageable pageable = PageRequest.of(page - 1, pageSize);
        Page<KnowledgeItem> itemPage = knowledgeItemRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);

        return PageResponse.from(itemPage, KnowledgeItemDTO::fromEntity);
    }

    /**
     * 生成面试编号: MS-YYYYMMDD-NNN
     */
    private String generateSessionNumber(InterviewSession session, Long userId) {
        LocalDate sessionDate = session.getCreatedAt().toLocalDate();
        String datePart = sessionDate.format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        // 查询该用户当天的所有面试，按时间排序确定序号
        Page<InterviewSession> daySessionsPage = sessionRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 1000));
        List<InterviewSession> daySessions = daySessionsPage.getContent().stream()
                .filter(s -> s.getCreatedAt().toLocalDate().equals(sessionDate))
                .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                .toList();

        int index = 1;
        for (int i = 0; i < daySessions.size(); i++) {
            if (daySessions.get(i).getId().equals(session.getId())) {
                index = i + 1;
                break;
            }
        }

        return String.format("MS-%s-%03d", datePart, index);
    }
}
