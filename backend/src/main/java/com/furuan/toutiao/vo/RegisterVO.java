package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 注册成功返回
 */
@Data
@AllArgsConstructor
public class RegisterVO {

    private Long userId;
    private String username;
    private String nickname;
    private String role;
    private String createdAt;
}
