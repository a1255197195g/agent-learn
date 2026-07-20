package com.example.ssechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ssechat.domain.SysUserPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<SysUserPO> {
}
