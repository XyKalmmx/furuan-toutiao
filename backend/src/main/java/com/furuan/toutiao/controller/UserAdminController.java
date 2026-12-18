package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.dto.AdminUserCreateRequest;
import com.furuan.toutiao.dto.UserRoleRequest;
import com.furuan.toutiao.dto.UserStatusRequest;
import com.furuan.toutiao.service.UserAdminService;
import com.furuan.toutiao.vo.RegisterVO;
import com.furuan.toutiao.vo.UserListVO;
import com.furuan.toutiao.vo.UserRoleVO;
import com.furuan.toutiao.vo.UserStatusVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口：与 UserController 共用 /api/user 前缀，
 * 路径与注册/登录接口不冲突，且不修改已有注册/登录方法
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;

    /**
     * 用户列表：仅管理员，支持分页与用户名/角色/状态筛选
     */
    @GetMapping("/list")
    public Result<UserListVO> list(@RequestParam(required = false) String username,
                                   @RequestParam(required = false) String role,
                                   @RequestParam(required = false) String status,
                                   @RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int pageSize,
                                   @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok(userAdminService.list(username, role, status, page, pageSize, authorization));
    }

    /**
     * 新建账号：仅管理员；后台自助注册关闭后，新账号统一由管理员创建并分配角色
     */
    @PostMapping("/create")
    public Result<RegisterVO> create(@RequestHeader(value = "Authorization", required = false) String authorization,
                                     @Valid @RequestBody AdminUserCreateRequest request) {
        return Result.ok("账号已创建", userAdminService.create(request, authorization));
    }

    /**
     * 修改用户状态：仅管理员，禁止操作自己
     */
    @PutMapping("/status/{id}")
    public Result<UserStatusVO> updateStatus(@PathVariable Long id,
                                             @RequestHeader(value = "Authorization", required = false) String authorization,
                                             @Valid @RequestBody UserStatusRequest request) {
        return Result.ok("账号状态已更新", userAdminService.updateStatus(id, request, authorization));
    }

    /**
     * 调整用户角色：仅管理员，禁止操作自己
     */
    @PutMapping("/role/{id}")
    public Result<UserRoleVO> updateRole(@PathVariable Long id,
                                         @RequestHeader(value = "Authorization", required = false) String authorization,
                                         @Valid @RequestBody UserRoleRequest request) {
        return Result.ok("角色已调整", userAdminService.updateRole(id, request, authorization));
    }
}
