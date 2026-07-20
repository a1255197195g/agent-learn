package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.DocChunkMappingPO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DocChunkMappingMapper extends BaseMapper<DocChunkMappingPO> {

    @Select("SELECT vector_id FROM doc_chunk_mapping WHERE document_id = #{documentId}")
    List<String> listVectorIdsByDocumentId(Long documentId);

    @Delete("DELETE FROM doc_chunk_mapping WHERE document_id = #{documentId}")
    void deleteByDocumentId(Long documentId);
}
