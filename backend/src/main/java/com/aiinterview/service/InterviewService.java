package com.aiinterview.service;

import com.aiinterview.dto.*;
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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterviewService {

    private final InterviewSessionRepository sessionRepository;
    private final InterviewQuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final ResumeRepository resumeRepository;
    private final CompanyRepository companyRepository;
    private final AIService aiService;

    @Transactional
    public InterviewSessionDTO createSession(CreateSessionRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewSession.InterviewSessionBuilder builder = InterviewSession.builder()
                .user(user)
                .jobTitle(request.getJobTitle())
                .jobDescription(request.getJobDescription())
                .aiModel(request.getAiModel() != null ? request.getAiModel() : "gpt-4o-mini")
                .asrProvider(request.getAsrProvider() != null ? request.getAsrProvider() : "openai");

        if (request.getResumeId() != null) {
            Resume resume = resumeRepository.findByIdAndUserId(request.getResumeId(), user.getId())
                    .orElseThrow(() -> new BusinessException(1004, "简历不存在"));
            builder.resume(resume);
        }
        if (request.getCompanyId() != null) {
            Company company = companyRepository.findByIdAndUserId(request.getCompanyId(), user.getId())
                    .orElseThrow(() -> new BusinessException(1004, "公司信息不存在"));
            builder.company(company);
        }

        InterviewSession session = sessionRepository.save(builder.build());
        log.info("面试会话创建: id={}, userId={}", session.getId(), user.getId());

        return InterviewSessionDTO.fromEntity(session);
    }

    /**
     * 非流式 AI 回答
     */
    @Transactional
    public AskQuestionResponse askQuestion(AskQuestionRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewSession session = sessionRepository.findByIdAndUserId(request.getSessionId(), user.getId())
                .orElseThrow(() -> new BusinessException(1004, "面试会话不存在"));

        String resumeContent = resolveResumeContent(request.getResumeId(), user.getId(), session);
        String companyInfo = resolveCompanyInfo(request.getCompanyId(), user.getId(), session);
        String jobTitle = request.getJobTitle() != null ? request.getJobTitle() : session.getJobTitle();
        String model = request.getAiModel() != null ? request.getAiModel() : session.getAiModel();

        long start = System.currentTimeMillis();
        String answer = aiService.generateAnswer(request.getQuestion(), resumeContent, companyInfo, jobTitle, model, user);
        int responseTimeMs = (int) (System.currentTimeMillis() - start);

        InterviewQuestion question = InterviewQuestion.builder()
                .session(session)
                .questionText(request.getQuestion())
                .questionSource(InterviewQuestion.QuestionSource.manual)
                .aiAnswerText(answer)
                .aiModelUsed(model)
                .responseTimeMs(responseTimeMs)
                .build();
        question = questionRepository.save(question);

        log.info("AI回答生成: questionId={}, sessionId={}, model={}, time={}ms",
                question.getId(), session.getId(), model, responseTimeMs);

        return new AskQuestionResponse(answer, model, responseTimeMs, question.getId());
    }

    /**
     * SSE 流式 AI 回答（分离 DB 操作和流式输出，避免事务长期占用连接）
     */
    public void askQuestionStream(AskQuestionRequest request, String username, SseEmitter emitter) {
        // 1. 先在事务中完成 DB 操作
        StreamContext ctx = prepareStreamContext(request, username);

        // 2. 事务结束后再进行流式输出（不占用数据库连接）
        long start = System.currentTimeMillis();
        try {
            // 发送 start 事件
            emitter.send(SseEmitter.event().data("{\"type\":\"start\",\"questionId\":" + ctx.questionId + "}"));

            // 流式获取 AI 回答，同时累积完整文本
            String fullAnswer = aiService.generateAnswerStream(request.getQuestion(), ctx.resumeContent, ctx.companyInfo, ctx.jobTitle, ctx.model, ctx.user, emitter);

            int responseTimeMs = (int) (System.currentTimeMillis() - start);
            // 发送 done 事件
            emitter.send(SseEmitter.event().data("{\"type\":\"done\",\"responseTimeMs\":" + responseTimeMs + "}"));
            emitter.complete();

            // 3. 流式结束后，把完整答案保存到数据库
            saveStreamAnswer(ctx.questionId, fullAnswer, responseTimeMs);

            log.info("AI流式回答完成: questionId={}, sessionId={}, model={}, time={}ms",
                    ctx.questionId, request.getSessionId(), ctx.model, responseTimeMs);
        } catch (IOException e) {
            log.error("SSE发送失败", e);
            emitter.completeWithError(e);
        }
    }

    @Transactional
    public void saveStreamAnswer(Long questionId, String answerText, int responseTimeMs) {
        questionRepository.findById(questionId).ifPresent(q -> {
            q.setAiAnswerText(answerText);
            q.setResponseTimeMs(responseTimeMs);
            questionRepository.save(q);
        });
    }

    @Transactional
    protected StreamContext prepareStreamContext(AskQuestionRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewSession session = sessionRepository.findByIdAndUserId(request.getSessionId(), user.getId())
                .orElseThrow(() -> new BusinessException(1004, "面试会话不存在"));

        String resumeContent = resolveResumeContent(request.getResumeId(), user.getId(), session);
        String companyInfo = resolveCompanyInfo(request.getCompanyId(), user.getId(), session);
        String jobTitle = request.getJobTitle() != null ? request.getJobTitle() : session.getJobTitle();
        String model = request.getAiModel() != null ? request.getAiModel() : session.getAiModel();

        InterviewQuestion question = InterviewQuestion.builder()
                .session(session)
                .questionText(request.getQuestion())
                .questionSource(InterviewQuestion.QuestionSource.manual)
                .aiModelUsed(model)
                .build();
        question = questionRepository.save(question);

        return new StreamContext(question.getId(), resumeContent, companyInfo, jobTitle, model, user);
    }

    private record StreamContext(Long questionId, String resumeContent, String companyInfo, String jobTitle, String model, User user) {}

    @Transactional
    public InterviewSessionDTO completeSession(Long sessionId, Integer durationSeconds, String notes, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "面试会话不存在"));

        session.setSessionStatus(InterviewSession.SessionStatus.completed);
        if (durationSeconds != null) session.setDurationSeconds(durationSeconds);
        if (notes != null) session.setNotes(notes);

        session = sessionRepository.save(session);
        log.info("面试会话完成: id={}", sessionId);

        return InterviewSessionDTO.fromEntity(session);
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewSessionDTO> getSessionList(String username, int page, int pageSize) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Pageable pageable = PageRequest.of(page - 1, pageSize);
        Page<InterviewSession> sessionPage = sessionRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);

        return PageResponse.from(sessionPage, session -> {
            InterviewSessionDTO dto = InterviewSessionDTO.fromEntityBrief(session);
            dto.setQuestionCount((int) questionRepository.countBySessionId(session.getId()));
            return dto;
        });
    }

    @Transactional(readOnly = true)
    public InterviewSessionDTO getSessionDetail(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewSession session = sessionRepository.findByIdAndUserIdWithQuestions(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "面试会话不存在"));

        return InterviewSessionDTO.fromEntityWithQuestions(session);
    }

    @Transactional
    public void updateQuestionFeedback(Long questionId, Integer feedback, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new BusinessException(1004, "问答记录不存在"));

        // 验证该问题属于当前用户
        if (!question.getSession().getUser().getId().equals(user.getId())) {
            throw new BusinessException(1003, "无权操作");
        }

        question.setUserFeedback(feedback);
        questionRepository.save(question);
    }

    @Transactional
    public void deleteSession(Long sessionId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        InterviewSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "面试会话不存在"));

        sessionRepository.delete(session); // CASCADE 自动删除关联的 questions
        log.info("面试会话删除: id={}, userId={}", sessionId, user.getId());
    }

    private String resolveResumeContent(Long resumeId, Long userId, InterviewSession session) {
        Resume resume = null;
        if (resumeId != null) {
            resume = resumeRepository.findByIdAndUserId(resumeId, userId).orElse(null);
        }
        if (resume == null && session.getResume() != null) {
            resume = session.getResume();
        }
        return resume != null ? resume.getParsedContent() : null;
    }

    private String resolveCompanyInfo(Long companyId, Long userId, InterviewSession session) {
        Company company = null;
        if (companyId != null) {
            company = companyRepository.findByIdAndUserId(companyId, userId).orElse(null);
        }
        if (company == null && session.getCompany() != null) {
            company = session.getCompany();
        }
        return company != null ? company.getCompanyInfo() : null;
    }
}
