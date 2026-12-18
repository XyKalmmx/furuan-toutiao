package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录成功返回
 */
@Data
@AllArgsConstructor
public class LoginVO {

    private String token;
    private String tokenType;
    private long expiresIn;
    private UserInfo user;
}
