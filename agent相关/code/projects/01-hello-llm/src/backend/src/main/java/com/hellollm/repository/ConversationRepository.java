package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ConversationRepository extends BaseMapper<Conversation> {

    @Select("SELECT * FROM llm_conversation WHERE user_id = #{userId} ORDER BY updated_at DESC")
    IPage<Conversation> findByUserId(Page<Conversation> page, @Param("userId") Long userId);

    @Select("SELECT * FROM llm_conversation WHERE uuid = #{uuid} LIMIT 1")
    Conversation findByUuid(@Param("uuid") String uuid);

    @Select("SELECT * FROM llm_conversation WHERE user_id = #{userId} AND is_pinned = true ORDER BY updated_at DESC")
    List<Conversation> findPinnedByUserId(@Param("userId") Long userId);
}
