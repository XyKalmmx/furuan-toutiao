package com.furuan.toutiao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表 user
 */
@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录账号 */
    private String username;

    /** BCrypt 加密后的密码，禁止明文 */
    private String password;

    private String nickname;

    /** 手机号（预留，用于找回密码） */
    private String phone;

    /** 邮箱（预留，用于找回密码） */
    private String email;

    /** USER / EDITOR / AUDITOR / ADMIN */
    private String role;

    /** ENABLED / DISABLED */
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
