package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.ChatMemoryPO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMemoryMapper extends BaseMapper<ChatMemoryPO> {

    /** 存在则更新 messages，不存在则插入（MySQL ON DUPLICATE KEY UPDATE） */
    @Insert("INSERT INTO chat_memory (memory_id, messages, update_time) " +
            "VALUES (#{memoryId}, #{messages}, NOW()) " +
            "ON DUPLICATE KEY UPDATE messages = #{messages}, update_time = NOW()")
    void upsert(ChatMemoryPO po);
}
