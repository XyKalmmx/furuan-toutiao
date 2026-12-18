package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.dto.StaffRegisterRequest;
import com.furuan.toutiao.service.UserService;
import com.furuan.toutiao.vo.RegisterVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台账号注册入口：支持管理员（ADMIN）、内容编辑（EDITOR）、审核员（AUDITOR）
 * 系统没有管理员时可直接初始化首个管理员；其余情况仅本机可注册，远程返回 403。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAuthController {

    private final UserService userService;

    /**
     * 注册后台账号
     * 请求体：{ username, password, nickname, role, agreePrivacy }
     */
    @PostMapping("/register")
    public Result<RegisterVO> registerStaff(@Valid @RequestBody StaffRegisterRequest request,
                                            HttpServletRequest httpRequest) {
        return Result.ok("后台账号注册成功", userService.registerStaff(request, isLocalRequest(httpRequest)));
    }

    /**
     * 判断是否本机请求：仅用于放行本机的后台账号注册
     */
    private boolean isLocalRequest(HttpServletRequest request) {
        String address = request.getRemoteAddr();
        return "127.0.0.1".equals(address)
                || "0:0:0:0:0:0:0:1".equals(address)
                || "::1".equals(address);
    }
}
