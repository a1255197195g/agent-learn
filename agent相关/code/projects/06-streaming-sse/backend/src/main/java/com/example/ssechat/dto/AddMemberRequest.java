package com.example.ssechat.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddMemberRequest {

    @NotNull
    private Long userId;

    /** KB_OWNER 或 KB_MEMBER */
    @NotNull
    private String roleCode;
}
