package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 调整用户角色请求
 */
@Data
public class UserRoleRequest {

    /** USER / EDITOR / AUDITOR / ADMIN */
    @NotBlank(message = "请选择用户角色")
    private String role;
}
