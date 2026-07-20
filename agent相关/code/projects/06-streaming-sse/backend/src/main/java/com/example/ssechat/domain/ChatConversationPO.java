package com.example.ssechat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 会话实体：主键使用雪花算法（ASSIGN_ID），不用数据库自增，
 * 因为该 id 会暴露在 URL 中，自增 ID 连续可猜易被枚举遍历。
 */
@Data
@TableName("chat_conversation")
public class ChatConversationPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String title;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
