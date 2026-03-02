package com.aiinterview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AskQuestionResponse {
    private String answer;
    private String aiModel;
    private Integer responseTimeMs;
    private Long questionId;
}
