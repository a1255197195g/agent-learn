package com.example.ssechat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** 会话消息明细表实体，用于前端历史回显 */
@Data
@TableName("chat_message")
public class ChatMessagePO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private String role;       // user / assistant
    private String content;
    private String toolCalls;  // JSON 数组字符串
    private Boolean truncated; // 是否被用户中断
    private LocalDateTime createTime;
}
