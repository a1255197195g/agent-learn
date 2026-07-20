package com.example.ssechat.dto;

import lombok.Builder;
import lombok.Data;

/**
 * SSE 统一事件封装（见文档 4.5 节 EventData 协议）。
 * type 枚举：message_start / token / tool_call / tool_result /
 *            message_end / conversation_created / conversation_title_updated / error
 */
@Data
@Builder
public class ChatEventData {
    private String type;
    private String sessionId;
    private Object data;
    @Builder.Default
    // 这个字段什么时候赋值，是创建对象时，还是在发送事件时赋值？目前是创建对象时赋值，后续可以考虑在发送事件时赋值
    private long timestamp = System.currentTimeMillis();
}
