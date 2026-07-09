package com.hellollm.model.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatRequest {

    private String conversationId;

    @NotBlank(message = "消息内容不能为空")
    private String content;

    private String model;

    @Min(value = 0, message = "温度最小值为0")
    @Max(value = 2, message = "温度最大值为2")
    private BigDecimal temperature;

    @Min(value = 0, message = "top_p最小值为0")
    @Max(value = 1, message = "top_p最大值为1")
    private BigDecimal topP;

    private Integer maxTokens;

    private List<MessageItem> history;

    private String systemPrompt;

    private Boolean stream;

    private Map<String, Object> extraParams;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MessageItem {
        private String role;
        private String content;
    }
}
