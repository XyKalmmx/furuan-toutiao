package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员新建账号请求：后台注册入口关闭后，新账号统一由管理员创建
 */
@Data
public class AdminUserCreateRequest {

    @NotBlank(message = "请填写账号")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "账号需为 4–20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请填写密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,20}$", message = "密码需为 8–20 位且同时包含字母和数字")
    private String password;

    @Size(max = 50, message = "昵称不能超过 50 个字符")
    private String nickname;

    @NotBlank(message = "请选择角色")
    @Pattern(regexp = "^(USER|EDITOR|AUDITOR|ADMIN)$", message = "角色仅支持 USER / EDITOR / AUDITOR / ADMIN")
    private String role;
}
