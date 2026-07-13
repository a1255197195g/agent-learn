package com.hellollm.service;

import com.hellollm.config.JwtUtils;
import com.hellollm.model.dto.request.LoginRequest;
import com.hellollm.model.dto.request.RegisterRequest;
import com.hellollm.model.dto.response.AuthResponse;
import com.hellollm.model.entity.User;
import com.hellollm.repository.UserRepository;
import com.hellollm.common.ResultCode;
import com.hellollm.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    public AuthResponse register(RegisterRequest request) {
        User existingUser = userRepository.findByUsername(request.getUsername());
        if (existingUser != null) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }

        User existingEmail = userRepository.findByEmail(request.getEmail());
        if (existingEmail != null) {
            throw new BusinessException(ResultCode.EMAIL_EXISTS);
        }

        User user = new User();
        user.setUuid(UUID.randomUUID().toString());
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setDefaultModel("gpt-3.5-turbo");
        user.setDefaultTemperature(new java.math.BigDecimal("0.70"));
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.insert(user);

        String token = jwtUtils.generateToken(user.getUsername(), user.getId());

        return AuthResponse.builder()
                .userId(user.getUuid())
                .username(user.getUsername())
                .email(user.getEmail())
                .token(token)
                .expiresIn(jwtUtils.getExpiration() / 1000)
                .build();
    }

    public AuthResponse login(LoginRequest request) {

        /***
         * 根据用户名，从数据库中获取用户数据
         */
        User user = userRepository.findByUsername(request.getUsername());
        /***
         * 如果用户不存在，直接返回报错。
         */
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        /***
         * 
         */
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        //如果用户的状态为0 ，则表示不可使用。
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }

        //设置最后登陆时间。
        user.setLastLoginAt(LocalDateTime.now());
        //更新用户表关于当前用户的最后的登录时间。
        userRepository.updateById(user);

        //生成 jwt
        String token = jwtUtils.generateToken(user.getUsername(), user.getId());

        //返回给用户。
        return AuthResponse.builder()
                .userId(user.getUuid())
                .username(user.getUsername())
                .email(user.getEmail())
                .token(token)
                .expiresIn(jwtUtils.getExpiration() / 1000)
                .build();
    }
}
