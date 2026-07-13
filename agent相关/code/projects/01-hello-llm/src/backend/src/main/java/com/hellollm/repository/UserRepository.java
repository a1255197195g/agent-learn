package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hellollm.model.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserRepository extends BaseMapper<User> {

    @Select("SELECT * FROM llm_user WHERE username = #{username} LIMIT 1")
    User findByUsername(@Param("username") String username);

    @Select("SELECT * FROM llm_user WHERE email = #{email} LIMIT 1")
    User findByEmail(@Param("email") String email);

    @Select("SELECT * FROM llm_user WHERE uuid = #{uuid} LIMIT 1")
    User findByUuid(@Param("uuid") String uuid);

    @Select("SELECT id FROM llm_user WHERE username = #{username} LIMIT 1")
    Long findUserIdByUsername(@Param("username") String username);

    @Update("UPDATE llm_user SET default_model = #{defaultModel}, default_temperature = #{defaultTemperature}, " +
            "openai_api_key = #{openaiApiKey}, anthropic_api_key = #{anthropicApiKey}, " +
            "dashscope_api_key = #{dashscopeApiKey}, deepseek_api_key = #{deepseekApiKey}, " +
            "updated_at = NOW() WHERE username = #{username}")
    void updateSettingsByUsername(@Param("username") String username,
                                 @Param("defaultModel") String defaultModel,
                                 @Param("defaultTemperature") java.math.BigDecimal defaultTemperature,
                                 @Param("openaiApiKey") String openaiApiKey,
                                 @Param("anthropicApiKey") String anthropicApiKey,
                                 @Param("dashscopeApiKey") String dashscopeApiKey,
                                 @Param("deepseekApiKey") String deepseekApiKey);
}
