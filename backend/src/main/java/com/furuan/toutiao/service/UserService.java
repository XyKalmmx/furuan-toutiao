package com.furuan.toutiao.service;

import com.furuan.toutiao.dto.LoginRequest;
import com.furuan.toutiao.dto.AdminUserCreateRequest;
import com.furuan.toutiao.dto.RegisterRequest;
import com.furuan.toutiao.dto.StaffRegisterRequest;
import com.furuan.toutiao.vo.LoginVO;
import com.furuan.toutiao.vo.RegisterVO;

public interface UserService {

    RegisterVO register(RegisterRequest request);

    /**
     * 注册后台账号（ADMIN / EDITOR / AUDITOR）
     * 系统没有管理员时可远程初始化首个管理员；其余后台账号注册仅允许本机请求
     */
    RegisterVO registerStaff(StaffRegisterRequest request, boolean localRequest);

    /**
     * 管理员创建账号：后台自助注册关闭后，新账号统一由管理员创建
     */
    RegisterVO createUserByAdmin(AdminUserCreateRequest request);

    LoginVO login(LoginRequest request);
}
