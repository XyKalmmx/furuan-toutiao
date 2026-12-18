package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录返回的用户信息（不含密码）
 */
@Data
@AllArgsConstructor
public class UserInfo {

    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private String role;
}
