package com.aiinterview.service;

import com.aiinterview.entity.User;
import com.aiinterview.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class AIService {

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Value("${ai.openai.api-key:}")
    private String openaiApiKey;
    @Value("${ai.openai.base-url:https://api.openai.com/v1}")
    private String openaiBaseUrl;

    @Value("${ai.deepseek.api-key:}")
    private String deepseekApiKey;
    @Value("${ai.deepseek.base-url:https://api.deepseek.com/v1}")
    private String deepseekBaseUrl;

    @Value("${ai.groq.api-key:}")
    private String groqApiKey;
    @Value("${ai.groq.base-url:https://api.groq.com/openai/v1}")
    private String groqBaseUrl;

    private static final String SYSTEM_PROMPT = """
            你是一位专业的面试辅助助手。你的任务是根据候选人的简历和目标公司信息，为面试问题生成专业、自然、有说服力的回答建议。

            要求：
            1. 回答要自然流畅，像真人在面试中的回答，不要有AI痕迹
            2. 紧密结合候选人的实际经历和技能
            3. 针对目标公司和岗位特点，突出相关优势
            4. 使用 STAR 法则组织行为面试类回答
            5. 技术问题要专业准确，适当展示深度
            6. 回答长度适中，核心内容控制在 200-500 字
            7. 使用第一人称回答
            """;

    public AIService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    /**
     * 非流式调用 AI 生成回答
     */
    public String generateAnswer(String question, String resumeContent, String companyInfo,
                                  String jobTitle, String model, User user) {
        String userPrompt = buildUserPrompt(question, resumeContent, companyInfo, jobTitle);
        ProviderConfig config = resolveProvider(model, user);

        ObjectNode requestBody = buildChatRequestBody(config.model, SYSTEM_PROMPT, userPrompt, false);

        Request request = new Request.Builder()
                .url(config.baseUrl + "/chat/completions")
                .addHeader("Authorization", "Bearer " + config.apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody.toString(), MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errBody = response.body() != null ? response.body().string() : "";
                log.error("AI API调用失败: status={}, body={}", response.code(), errBody);
                throw new BusinessException(4001, "AI服务调用失败");
            }

            JsonNode json = objectMapper.readTree(response.body().string());
            return json.path("choices").path(0).path("message").path("content").asText();
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            log.error("AI API请求异常", e);
            throw new BusinessException(4002, "AI服务请求超时");
        }
    }

    /**
     * SSE 流式调用 AI 生成回答，返回累积的完整回答文本
     */
    public String generateAnswerStream(String question, String resumeContent, String companyInfo,
                                      String jobTitle, String model, User user, SseEmitter emitter) {
        String userPrompt = buildUserPrompt(question, resumeContent, companyInfo, jobTitle);
        ProviderConfig config = resolveProvider(model, user);

        ObjectNode requestBody = buildChatRequestBody(config.model, SYSTEM_PROMPT, userPrompt, true);

        Request request = new Request.Builder()
                .url(config.baseUrl + "/chat/completions")
                .addHeader("Authorization", "Bearer " + config.apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody.toString(), MediaType.parse("application/json")))
                .build();

        StringBuilder fullAnswer = new StringBuilder();

        try {
            Response response = httpClient.newCall(request).execute();
            if (!response.isSuccessful()) {
                emitter.send(SseEmitter.event().data("{\"type\":\"error\",\"error\":\"AI服务调用失败\"}"));
                emitter.complete();
                return "";
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();
                        if ("[DONE]".equals(data)) {
                            break;
                        }
                        try {
                            JsonNode chunk = objectMapper.readTree(data);
                            String content = chunk.path("choices").path(0)
                                    .path("delta").path("content").asText("");
                            if (!content.isEmpty()) {
                                fullAnswer.append(content);
                                ObjectNode event = objectMapper.createObjectNode();
                                event.put("type", "content");
                                event.put("text", content);
                                emitter.send(SseEmitter.event().data(event.toString()));
                            }
                        } catch (Exception e) {
                            log.debug("SSE chunk解析跳过: {}", data);
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.error("AI SSE流式调用异常", e);
            try {
                emitter.send(SseEmitter.event().data("{\"type\":\"error\",\"error\":\"AI服务连接中断\"}"));
            } catch (IOException ignored) {}
        }

        return fullAnswer.toString();
    }

    /**
     * 使用视觉模型分析截图，提取面试问题文字
     */
    public String analyzeScreenshot(byte[] imageData, String mimeType, User user) {
        String effectiveGroqBaseUrl = firstNonBlank(user != null ? user.getGroqBaseUrl() : null, groqBaseUrl);
        String effectiveGroqApiKey = firstNonBlank(user != null ? user.getGroqApiKey() : null, groqApiKey);
        String base64Image = java.util.Base64.getEncoder().encodeToString(imageData);

        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", "meta-llama/llama-4-scout-17b-16e-instruct");
        body.put("max_tokens", 1024);
        body.put("temperature", 0.1);

        ArrayNode messages = body.putArray("messages");

        ObjectNode userMsg = objectMapper.createObjectNode();
        userMsg.put("role", "user");
        ArrayNode contentArr = userMsg.putArray("content");

        // 文本部分
        ObjectNode textPart = objectMapper.createObjectNode();
        textPart.put("type", "text");
        textPart.put("text", "这是一个面试场景的屏幕截图。请仔细分析截图内容，提取其中的面试问题或题目文字。只返回提取到的问题文字内容，不要添加任何解释或额外文字。如果截图中有代码题，也请完整提取。如果没有找到明确的面试问题，请描述截图中的主要文字内容。");
        contentArr.add(textPart);

        // 图片部分
        ObjectNode imagePart = objectMapper.createObjectNode();
        imagePart.put("type", "image_url");
        ObjectNode imageUrl = objectMapper.createObjectNode();
        imageUrl.put("url", "data:" + mimeType + ";base64," + base64Image);
        imagePart.set("image_url", imageUrl);
        contentArr.add(imagePart);

        messages.add(userMsg);

        Request request = new Request.Builder()
                .url(effectiveGroqBaseUrl + "/chat/completions")
                .addHeader("Authorization", "Bearer " + effectiveGroqApiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body.toString(), MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errBody = response.body() != null ? response.body().string() : "";
                log.error("视觉模型调用失败: status={}, body={}", response.code(), errBody);
                throw new BusinessException(4001, "截图分析失败");
            }

            JsonNode json = objectMapper.readTree(response.body().string());
            String result = json.path("choices").path(0).path("message").path("content").asText("");
            log.info("截图分析成功, 提取文字长度: {}", result.length());
            return result.trim();
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            log.error("视觉模型请求异常", e);
            throw new BusinessException(4002, "截图分析请求失败");
        }
    }

    private String buildUserPrompt(String question, String resumeContent, String companyInfo, String jobTitle) {
        StringBuilder sb = new StringBuilder();

        if (resumeContent != null && !resumeContent.isBlank()) {
            sb.append("## 候选人简历\n").append(resumeContent).append("\n\n");
        }

        if (companyInfo != null && !companyInfo.isBlank()) {
            sb.append("## 公司背景信息\n").append(companyInfo).append("\n\n");
        }

        if (jobTitle != null && !jobTitle.isBlank()) {
            sb.append("## 面试岗位\n").append(jobTitle).append("\n\n");
        }

        sb.append("## 面试官的问题\n").append(question);
        sb.append("\n\n请生成一个专业、自然的面试回答建议：");

        return sb.toString();
    }

    private ObjectNode buildChatRequestBody(String model, String systemPrompt, String userPrompt, boolean stream) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("max_tokens", 2048);
        body.put("temperature", 0.7);
        body.put("stream", stream);

        ArrayNode messages = body.putArray("messages");

        ObjectNode systemMsg = objectMapper.createObjectNode();
        systemMsg.put("role", "system");
        systemMsg.put("content", systemPrompt);
        messages.add(systemMsg);

        ObjectNode userMsg = objectMapper.createObjectNode();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);

        return body;
    }

    private ProviderConfig resolveProvider(String model, User user) {
        if (model == null) model = "gpt-4o-mini";

        return switch (model.toLowerCase()) {
            case "deepseek-chat", "deepseek-v3" -> new ProviderConfig(
                    firstNonBlank(user != null ? user.getDeepseekBaseUrl() : null, deepseekBaseUrl),
                    firstNonBlank(user != null ? user.getDeepseekApiKey() : null, deepseekApiKey),
                    "deepseek-chat");
            case "llama-3.3-70b-versatile", "groq" -> new ProviderConfig(
                    firstNonBlank(user != null ? user.getGroqBaseUrl() : null, groqBaseUrl),
                    firstNonBlank(user != null ? user.getGroqApiKey() : null, groqApiKey),
                    "llama-3.3-70b-versatile");
            default -> new ProviderConfig(
                    firstNonBlank(user != null ? user.getOpenaiBaseUrl() : null, openaiBaseUrl),
                    firstNonBlank(user != null ? user.getOpenaiApiKey() : null, openaiApiKey),
                    model);
        };
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }

    private record ProviderConfig(String baseUrl, String apiKey, String model) {}
}
