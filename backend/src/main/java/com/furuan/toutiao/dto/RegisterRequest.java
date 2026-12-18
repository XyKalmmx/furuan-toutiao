package com.furuan.toutiao.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "请填写用户名")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名需为 4–20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请填写密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,20}$", message = "密码需为 8–20 位且同时包含字母和数字")
    private String password;

    @Size(max = 50, message = "昵称不能超过 50 个字符")
    private String nickname;

    @Size(max = 20, message = "手机号不能超过 20 个字符")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 100, message = "邮箱不能超过 100 个字符")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotNull(message = "请先阅读并同意隐私说明")
    @AssertTrue(message = "请先阅读并同意隐私说明")
    private Boolean agreePrivacy;
}
