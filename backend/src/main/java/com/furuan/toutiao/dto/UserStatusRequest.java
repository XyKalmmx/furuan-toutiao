package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 修改用户状态请求
 */
@Data
public class UserStatusRequest {

    /** ENABLED / DISABLED */
    @NotBlank(message = "请选择账号状态")
    private String status;
}
