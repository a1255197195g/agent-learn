package com.hellollm.service;

import com.hellollm.config.JwtUtils;
import com.hellollm.model.dto.request.LoginRequest;
import com.hellollm.model.dto.request.RegisterRequest;
import com.hellollm.model.dto.response.AuthResponse;
import com.hellollm.model.entity.User;
import com.hellollm.repository.UserRepository;
import com.hellollm.common.ResultCode;
import com.hellollm.exception.BusinessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.findByUsername(request.getUsername()) != null) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }

        if (userRepository.findByEmail(request.getEmail()) != null) {
            throw new BusinessException(ResultCode.EMAIL_EXISTS);
        }

        User user = User.builder()
                .uuid(UUID.randomUUID().toString())
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .defaultModel("gpt-3.5-turbo")
                .defaultTemperature(new java.math.BigDecimal("0.70"))
                .status(1)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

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
        User user = userRepository.findByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.updateById(user);

        String token = jwtUtils.generateToken(user.getUsername(), user.getId());

        return AuthResponse.builder()
                .userId(user.getUuid())
                .username(user.getUsername())
                .email(user.getEmail())
                .token(token)
                .expiresIn(jwtUtils.getExpiration() / 1000)
                .build();
    }
}
