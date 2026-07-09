package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MessageRepository extends BaseMapper<Message> {

    IPage<Message> findByConversationId(Page<Message> page, @Param("conversationId") Long conversationId);

    List<Message> findAllByConversationIdOrderByCreatedAt(@Param("conversationId") Long conversationId);

    Message findLastByConversationId(@Param("conversationId") Long conversationId);

    Integer countByConversationId(@Param("conversationId") Long conversationId);

    Integer sumTokensByConversationId(@Param("conversationId") Long conversationId);
}
