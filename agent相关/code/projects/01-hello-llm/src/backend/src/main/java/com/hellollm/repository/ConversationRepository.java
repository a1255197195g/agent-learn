package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ConversationRepository extends BaseMapper<Conversation> {

    IPage<Conversation> findByUserId(Page<Conversation> page, @Param("userId") Long userId);

    Conversation findByUuid(@Param("uuid") String uuid);

    List<Conversation> findPinnedByUserId(@Param("userId") Long userId);
}
