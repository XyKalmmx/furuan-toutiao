package com.furuan.toutiao.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台账号注册请求：可注册管理员 / 内容编辑 / 审核员
 */
@Data
public class StaffRegisterRequest {

    @NotBlank(message = "请填写账号")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "账号需为 4–20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请填写密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,20}$", message = "密码需为 8–20 位且同时包含字母和数字")
    private String password;

    @Size(max = 50, message = "昵称不能超过 50 个字符")
    private String nickname;

    /** 账号角色：ADMIN / EDITOR / AUDITOR */
    @NotBlank(message = "请选择账号角色")
    @Pattern(regexp = "^(ADMIN|EDITOR|AUDITOR)$", message = "角色仅支持 ADMIN / EDITOR / AUDITOR")
    private String role;

    @NotNull(message = "请先确认注册信息")
    @AssertTrue(message = "请先确认注册信息")
    private Boolean agreePrivacy;
}
