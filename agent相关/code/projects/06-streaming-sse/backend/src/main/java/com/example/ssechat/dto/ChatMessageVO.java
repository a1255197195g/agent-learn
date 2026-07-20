package com.example.ssechat.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 历史消息展示 VO，与实时 SSE 事件的 data 结构保持一致，
 * 便于前端复用同一套渲染组件处理"实时"和"回放"两种场景。
 */
@Data
public class ChatMessageVO {
    private Long id;
    private String role;
    private String content;
    private List<ToolTraceVO> toolCalls;
    private Boolean truncated;
    private LocalDateTime createTime;
}
