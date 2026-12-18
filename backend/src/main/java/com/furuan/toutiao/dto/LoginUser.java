package com.furuan.toutiao.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 从 JWT 中解析出的当前登录用户
 */
@Data
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String username;

    /** USER / EDITOR / AUDITOR / ADMIN */
    private String role;
}
