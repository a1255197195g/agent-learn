package com.hellollm.filter;

import com.hellollm.common.Result;
import com.hellollm.common.ResultCode;
import com.hellollm.config.DemoUserInitializer;
import com.hellollm.config.JwtUtils;
import com.hellollm.model.entity.User;
import com.hellollm.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String DEMO_TOKEN_PREFIX = "demo-";

    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(JwtUtils jwtUtils, UserRepository userRepository, ObjectMapper objectMapper) {
        this.jwtUtils = jwtUtils;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        String token = null;

        // Try Authorization header first
        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }
        
        // Fallback to URL parameter (for EventSource SSE)
        if (!StringUtils.hasText(token)) {
            token = request.getParameter("token");
        }

        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (token.startsWith(DEMO_TOKEN_PREFIX)) {
            handleDemoToken(response, filterChain, request);
            return;
        }

        try {
            if (jwtUtils.isTokenExpired(token)) {
                sendErrorResponse(response, ResultCode.TOKEN_EXPIRED);
                return;
            }

            String username = jwtUtils.extractUsername(token);
            User user = userRepository.findByUsername(username);

            if (user == null) {
                sendErrorResponse(response, ResultCode.USER_NOT_EXIST);
                return;
            }

            authenticateAsUser(user, request);

            filterChain.doFilter(request, response);

        } catch (Exception e) {
            logger.error("JWT authentication error", e);
            sendErrorResponse(response, ResultCode.TOKEN_INVALID);
        }
    }

    private void handleDemoToken(HttpServletResponse response, FilterChain filterChain, HttpServletRequest request)
            throws IOException, ServletException {
        User demo = userRepository.findByUsername(DemoUserInitializer.DEMO_USERNAME);
        if (demo == null) {
            sendErrorResponse(response, ResultCode.USER_NOT_EXIST);
            return;
        }
        authenticateAsUser(demo, request);
        filterChain.doFilter(request, response);
    }

    private void authenticateAsUser(User user, HttpServletRequest request) {
        Map<String, Object> principal = new HashMap<>();
        principal.put("userId", user.getId());
        principal.put("username", user.getUsername());

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void sendErrorResponse(HttpServletResponse response, ResultCode resultCode) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        Result<?> result = Result.error(resultCode);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
