package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 用户管理列表项，手机号与邮箱只返回脱敏值
 */
@Data
@AllArgsConstructor
public class UserAdminVO {

    private Long userId;

    private String username;

    private String nickname;

    /** 脱敏手机号，如 138****5678；无值返回 null */
    private String phoneMasked;

    /** 脱敏邮箱，如 z***@example.com；无值返回 null */
    private String emailMasked;

    /** USER / EDITOR / AUDITOR / ADMIN */
    private String role;

    /** ENABLED / DISABLED / CANCELED */
    private String status;

    /** 创建时间，ISO 8601 带 +08:00 */
    private String createTime;
}
