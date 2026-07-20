package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.DocKnowledgeBaseMemberPO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DocKnowledgeBaseMemberMapper extends BaseMapper<DocKnowledgeBaseMemberPO> {

    @Select("SELECT COUNT(1) FROM doc_knowledge_base_member WHERE knowledge_base_id = #{kbId} AND user_id = #{userId}")
    int existsCount(Long kbId, Long userId);

    @Select("SELECT sr.code FROM doc_knowledge_base_member dkbm " +
            "JOIN sys_role sr ON dkbm.role_id = sr.id " +
            "WHERE dkbm.knowledge_base_id = #{kbId} AND dkbm.user_id = #{userId}")
    String getRoleCode(Long kbId, Long userId);

    @Select("SELECT knowledge_base_id FROM doc_knowledge_base_member WHERE user_id = #{userId}")
    List<Long> listKnowledgeBaseIdsByUserId(Long userId);

    @Delete("DELETE FROM doc_knowledge_base_member WHERE knowledge_base_id = #{kbId} AND user_id = #{userId}")
    void deleteMember(Long kbId, Long userId);
}
