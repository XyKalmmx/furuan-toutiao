package com.furuan.toutiao.service;

import com.furuan.toutiao.dto.AdminUserCreateRequest;
import com.furuan.toutiao.dto.UserRoleRequest;
import com.furuan.toutiao.dto.UserStatusRequest;
import com.furuan.toutiao.vo.RegisterVO;
import com.furuan.toutiao.vo.UserListVO;
import com.furuan.toutiao.vo.UserRoleVO;
import com.furuan.toutiao.vo.UserStatusVO;

public interface UserAdminService {

    /**
     * 用户列表：仅管理员，支持分页与用户名/角色/状态筛选，手机号邮箱脱敏
     */
    UserListVO list(String username, String role, String status, int page, int pageSize, String authorization);

    /**
     * 新建账号：仅管理员，可指定 USER/EDITOR/AUDITOR/ADMIN 角色
     */
    RegisterVO create(AdminUserCreateRequest request, String authorization);

    /**
     * 修改用户状态：仅管理员，禁止操作自己
     */
    UserStatusVO updateStatus(Long userId, UserStatusRequest request, String authorization);

    /**
     * 调整用户角色：仅管理员，禁止操作自己，角色值限定 USER/EDITOR/AUDITOR/ADMIN
     */
    UserRoleVO updateRole(Long userId, UserRoleRequest request, String authorization);
}
