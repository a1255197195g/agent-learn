package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.ApiLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ApiLogRepository extends BaseMapper<ApiLog> {

    @Select("SELECT * FROM llm_api_log WHERE user_id = #{userId} ORDER BY created_at DESC")
    IPage<ApiLog> findByUserId(Page<ApiLog> page, @Param("userId") Long userId);

    @Select("SELECT 'total' as key, SUM(request_tokens + response_tokens) as value FROM llm_api_log WHERE user_id = #{userId} AND created_at BETWEEN #{startDate} AND #{endDate}")
    Map<String, Integer> sumTokensByDateRange(@Param("userId") Long userId,
                                               @Param("startDate") LocalDateTime startDate,
                                               @Param("endDate") LocalDateTime endDate);

    @Select("SELECT model as model, SUM(request_tokens + response_tokens) as tokens FROM llm_api_log WHERE user_id = #{userId} AND created_at BETWEEN #{startDate} AND #{endDate} GROUP BY model")
    List<Map<String, Object>> groupByModel(@Param("userId") Long userId,
                                            @Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);

    @Select("SELECT DATE(created_at) as date, SUM(request_tokens + response_tokens) as tokens FROM llm_api_log WHERE user_id = #{userId} AND created_at BETWEEN #{startDate} AND #{endDate} GROUP BY DATE(created_at)")
    List<Map<String, Object>> groupByDate(@Param("userId") Long userId,
                                            @Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);

    @Select("SELECT COALESCE(SUM(cost), 0) FROM llm_api_log WHERE user_id = #{userId} AND created_at BETWEEN #{startDate} AND #{endDate}")
    BigDecimal sumCostByDateRange(@Param("userId") Long userId,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate);
}
