package com.example.ssechat.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MemberVO {
    private Long userId;
    private String roleCode;
    private String roleName;
    private LocalDateTime joinTime;
}
