package com.example.ssechat.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** LangChain4j 会话记忆持久化实体（仅登录用户） */
@Data
@TableName("chat_memory")
public class ChatMemoryPO {
    @TableId
    private String memoryId;
    private String messages;
    private LocalDateTime updateTime;
}
