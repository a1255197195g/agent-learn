package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.Message;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MessageRepository extends BaseMapper<Message> {

    @Select("SELECT * FROM llm_message WHERE conversation_id = #{conversationId} ORDER BY created_at ASC")
    IPage<Message> findByConversationId(Page<Message> page, @Param("conversationId") Long conversationId);

    @Select("SELECT * FROM llm_message WHERE conversation_id = #{conversationId} ORDER BY created_at ASC")
    List<Message> findAllByConversationIdOrderByCreatedAt(@Param("conversationId") Long conversationId);

    @Select("SELECT * FROM llm_message WHERE conversation_id = #{conversationId} ORDER BY created_at DESC LIMIT 1")
    Message findLastByConversationId(@Param("conversationId") Long conversationId);

    @Select("SELECT COUNT(*) FROM llm_message WHERE conversation_id = #{conversationId}")
    Integer countByConversationId(@Param("conversationId") Long conversationId);

    @Select("SELECT COALESCE(SUM(prompt_tokens + completion_tokens), 0) FROM llm_message WHERE conversation_id = #{conversationId}")
    Integer sumTokensByConversationId(@Param("conversationId") Long conversationId);

    @Select("SELECT * FROM llm_message WHERE uuid = #{uuid} LIMIT 1")
    Message findByUuid(@Param("uuid") String uuid);

    @Delete("DELETE FROM llm_message WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
