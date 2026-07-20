package com.example.ssechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.domain.SysUserPO;
import com.example.ssechat.dto.LoginRequest;
import com.example.ssechat.dto.RegisterRequest;
import com.example.ssechat.dto.UserInfoVO;
import com.example.ssechat.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String SESSION_PREFIX = "session:";
    private static final long SESSION_TTL_DAYS = 7;

    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserInfoVO register(RegisterRequest req) {
        boolean exists = userMapper.selectCount(
                new LambdaQueryWrapper<SysUserPO>()
                        .eq(SysUserPO::getUsername, req.getUsername())) > 0;
        if (exists) {
            throw new AppException(ErrorCode.USERNAME_EXISTS);
        }

        SysUserPO user = new SysUserPO();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() != null && !req.getNickname().isBlank()
                ? req.getNickname() : req.getUsername());
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);

        return toVO(user);
    }

    /** 登录成功返回 session token */
    public String login(LoginRequest req) {
        SysUserPO user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUserPO>()
                        .eq(SysUserPO::getUsername, req.getUsername()));
        if (user == null) {
            throw new AppException(ErrorCode.PASSWORD_WRONG);
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new AppException(ErrorCode.PASSWORD_WRONG);
        }
        if (user.getStatus() != 1) {
            throw new AppException(ErrorCode.USER_DISABLED);
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(
                SESSION_PREFIX + token,
                String.valueOf(user.getId()),
                SESSION_TTL_DAYS, TimeUnit.DAYS);
        return token;
    }

    public void logout(String token) {
        redisTemplate.delete(SESSION_PREFIX + token);
    }

    /** 根据 session token 查询用户信息，token 无效返回 null */
    public UserInfoVO getUserByToken(String token) {
        String userIdStr = redisTemplate.opsForValue().get(SESSION_PREFIX + token);
        if (userIdStr == null) return null;
        SysUserPO user = userMapper.selectById(Long.parseLong(userIdStr));
        return user != null ? toVO(user) : null;
    }

    public Long getUserIdByToken(String token) {
        String userIdStr = redisTemplate.opsForValue().get(SESSION_PREFIX + token);
        return userIdStr != null ? Long.parseLong(userIdStr) : null;
    }

    private UserInfoVO toVO(SysUserPO user) {
        return UserInfoVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .build();
    }
}
