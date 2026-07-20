package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.DocDocumentPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DocDocumentMapper extends BaseMapper<DocDocumentPO> {

    @Update("UPDATE doc_document SET embedding_status = #{status} WHERE id = #{id}")
    void updateEmbeddingStatus(Long id, String status);
}
