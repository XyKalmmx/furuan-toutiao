package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 修改用户状态返回
 */
@Data
@AllArgsConstructor
public class UserStatusVO {

    private Long userId;

    /** ENABLED / DISABLED */
    private String status;

    /** 更新时间，ISO 8601 带 +08:00 */
    private String updateTime;
}
