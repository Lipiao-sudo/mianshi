package com.aiinterview.service;

import com.aiinterview.dto.TranscribeResponse;
import com.aiinterview.entity.User;
import com.aiinterview.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class ASRService {

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Value("${asr.openai.api-key:}")
    private String openaiApiKey;
    @Value("${asr.openai.base-url:https://api.openai.com/v1}")
    private String openaiBaseUrl;
    @Value("${asr.openai.model:whisper-1}")
    private String openaiModel;

    @Value("${asr.groq.api-key:}")
    private String groqApiKey;
    @Value("${asr.groq.base-url:https://api.groq.com/openai/v1}")
    private String groqBaseUrl;
    @Value("${asr.groq.model:whisper-large-v3}")
    private String groqModel;

    public ASRService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    public TranscribeResponse transcribe(MultipartFile audioFile, String language, String provider, User user) {
        if (audioFile == null || audioFile.isEmpty()) {
            throw new BusinessException(1001, "音频文件不能为空");
        }

        String baseUrl;
        String apiKey;
        String model;

        if ("groq".equalsIgnoreCase(provider)) {
            baseUrl = firstNonBlank(user != null ? user.getGroqBaseUrl() : null, groqBaseUrl);
            apiKey = firstNonBlank(user != null ? user.getGroqApiKey() : null, groqApiKey);
            model = groqModel;
        } else {
            baseUrl = firstNonBlank(user != null ? user.getOpenaiBaseUrl() : null, openaiBaseUrl);
            apiKey = firstNonBlank(user != null ? user.getOpenaiApiKey() : null, openaiApiKey);
            model = openaiModel;
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(4001, "语音识别服务API Key未配置");
        }

        try {
            String fileName = audioFile.getOriginalFilename();
            if (fileName == null) fileName = "audio.wav";

            String contentType = audioFile.getContentType();
            if (contentType == null) contentType = "audio/wav";

            MultipartBody.Builder bodyBuilder = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", fileName,
                            RequestBody.create(audioFile.getBytes(), MediaType.parse(contentType)))
                    .addFormDataPart("model", model)
                    .addFormDataPart("response_format", "json");

            if (language != null && !language.isBlank()) {
                bodyBuilder.addFormDataPart("language", language);
            }

            Request request = new Request.Builder()
                    .url(baseUrl + "/audio/transcriptions")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .post(bodyBuilder.build())
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errBody = response.body() != null ? response.body().string() : "";
                    log.error("ASR API调用失败: status={}, body={}", response.code(), errBody);
                    throw new BusinessException(4003, "语音识别失败");
                }

                JsonNode json = objectMapper.readTree(response.body().string());
                String text = json.path("text").asText("");
                double duration = json.path("duration").asDouble(0.0);
                String detectedLang = json.path("language").asText(language != null ? language : "zh");

                log.info("语音识别成功: provider={}, text_length={}", provider, text.length());
                return new TranscribeResponse(text, detectedLang, duration);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            log.error("ASR请求异常", e);
            throw new BusinessException(4003, "语音识别服务请求失败");
        }
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }
}
