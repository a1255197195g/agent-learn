package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.DocImagePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Mapper
public interface DocImageMapper extends BaseMapper<DocImagePO> {

    @Update("<script>" +
            "UPDATE doc_image SET status = 'USED', document_id = #{documentId} " +
            "WHERE url IN " +
            "<foreach collection='urls' item='u' open='(' separator=',' close=')'>#{u}</foreach>" +
            "</script>")
    void markUsed(Long documentId, Collection<String> urls);

    @Update("<script>" +
            "UPDATE doc_image SET status = 'UPLOADED', document_id = NULL " +
            "WHERE document_id = #{documentId} " +
            "<if test='urls != null and !urls.isEmpty()'>" +
            "AND url NOT IN <foreach collection='urls' item='u' open='(' separator=',' close=')'>#{u}</foreach>" +
            "</if>" +
            "<if test='urls == null or urls.isEmpty()'><!-- no exclusion --></if>" +
            "</script>")
    void markUnusedExcept(Long documentId, Collection<String> urls);

    @Select("SELECT * FROM doc_image WHERE status = 'UPLOADED' AND create_time &lt; #{threshold}")
    List<DocImagePO> listOrphans(LocalDateTime threshold);
}
