package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.ChatConversationPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatConversationMapper extends BaseMapper<ChatConversationPO> {
}
