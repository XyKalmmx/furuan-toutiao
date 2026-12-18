package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 调整用户角色返回
 */
@Data
@AllArgsConstructor
public class UserRoleVO {

    private Long userId;

    /** USER / EDITOR / AUDITOR / ADMIN */
    private String role;

    /** 更新时间，ISO 8601 带 +08:00 */
    private String updateTime;
}
