package com.furuan.toutiao.service.impl;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.AdminUserCreateRequest;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.dto.UserRoleRequest;
import com.furuan.toutiao.dto.UserStatusRequest;
import com.furuan.toutiao.entity.User;
import com.furuan.toutiao.mapper.UserAdminMapper;
import com.furuan.toutiao.mapper.UserMapper;
import com.furuan.toutiao.service.UserAdminService;
import com.furuan.toutiao.service.UserService;
import com.furuan.toutiao.vo.RegisterVO;
import com.furuan.toutiao.vo.UserAdminVO;
import com.furuan.toutiao.vo.UserListVO;
import com.furuan.toutiao.vo.UserRoleVO;
import com.furuan.toutiao.vo.UserStatusVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserAdminServiceImpl implements UserAdminService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private static final String ROLE_ADMIN = "ADMIN";

    /** 可分配的角色 */
    private static final Set<String> ASSIGNABLE_ROLES = Set.of("USER", "EDITOR", "AUDITOR", "ADMIN");

    /** 可设置的账号状态：本次仅支持启用/停用 */
    private static final Set<String> SETTABLE_STATUSES = Set.of("ENABLED", "DISABLED");

    /** 列表筛选允许的状态（含已注销） */
    private static final Set<String> FILTER_STATUSES = Set.of("ENABLED", "DISABLED", "CANCELED");

    private final UserMapper userMapper;
    private final UserAdminMapper userAdminMapper;
    private final JwtUtil jwtUtil;
    private final UserService userService;

    @Override
    public RegisterVO create(AdminUserCreateRequest request, String authorization) {
        requireAdmin(authorization);
        return userService.createUserByAdmin(request);
    }

    @Override
    public UserListVO list(String username, String role, String status, int page, int pageSize, String authorization) {
        requireAdmin(authorization);

        if (page < 1) {
            throw new BusinessException(400, "page 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > 50) {
            throw new BusinessException(400, "pageSize 取值范围为 1–50");
        }

        String usernameFilter = normalize(username);
        String roleFilter = normalize(role);
        String statusFilter = normalize(status);
        if (roleFilter != null && !ASSIGNABLE_ROLES.contains(roleFilter)) {
            throw new BusinessException(400, "角色参数只能为 USER、EDITOR、AUDITOR 或 ADMIN");
        }
        if (statusFilter != null && !FILTER_STATUSES.contains(statusFilter)) {
            throw new BusinessException(400, "状态参数只能为 ENABLED、DISABLED 或 CANCELED");
        }

        long offset = (long) (page - 1) * pageSize;
        List<User> users = userAdminMapper.selectAdminPage(
                usernameFilter, roleFilter, statusFilter, offset, pageSize);
        long total = userAdminMapper.countAdminList(usernameFilter, roleFilter, statusFilter);

        List<UserAdminVO> list = new ArrayList<>(users.size());
        for (User user : users) {
            list.add(new UserAdminVO(
                    user.getId(),
                    user.getUsername(),
                    user.getNickname(),
                    maskPhone(user.getPhone()),
                    maskEmail(user.getEmail()),
                    user.getRole(),
                    user.getStatus(),
                    format(user.getCreateTime())));
        }
        return new UserListVO(list, total, page, pageSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserStatusVO updateStatus(Long userId, UserStatusRequest request, String authorization) {
        LoginUser operator = requireAdmin(authorization);

        // 禁止操作自己，避免管理员锁死自己的账号
        if (userId != null && userId.equals(operator.getUserId())) {
            throw new BusinessException(403, "不能操作当前登录账号");
        }

        String status = request.getStatus() == null ? "" : request.getStatus().trim();
        if (!SETTABLE_STATUSES.contains(status)) {
            throw new BusinessException(400, "状态只能为 ENABLED 或 DISABLED");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        User update = new User();
        update.setId(userId);
        update.setStatus(status);
        update.setUpdateTime(now);
        userMapper.updateById(update);

        return new UserStatusVO(userId, status, format(now));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserRoleVO updateRole(Long userId, UserRoleRequest request, String authorization) {
        LoginUser operator = requireAdmin(authorization);

        // 禁止操作自己，避免管理员自行提权/降权
        if (userId != null && userId.equals(operator.getUserId())) {
            throw new BusinessException(403, "不能操作当前登录账号");
        }

        String role = request.getRole() == null ? "" : request.getRole().trim();
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw new BusinessException(400, "角色只能为 USER、EDITOR、AUDITOR 或 ADMIN");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        User update = new User();
        update.setId(userId);
        update.setRole(role);
        update.setUpdateTime(now);
        userMapper.updateById(update);

        return new UserRoleVO(userId, role, format(now));
    }

    /**
     * 用户管理接口统一角色校验：仅 ADMIN 可操作，其他角色 403
     */
    private LoginUser requireAdmin(String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        if (!ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(403, "仅管理员可访问账号管理接口");
        }
        return user;
    }

    /**
     * 手机号脱敏：保留前 3 位和后 4 位，如 138****5678
     */
    private String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String value = phone.trim();
        if (value.length() >= 7) {
            return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
        }
        return "****";
    }

    /**
     * 邮箱脱敏：保留首字符与域名，如 z***@example.com
     */
    private String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String value = email.trim();
        int atIndex = value.indexOf('@');
        if (atIndex <= 0) {
            return "***";
        }
        return value.charAt(0) + "***" + value.substring(atIndex);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).format(ISO_OFFSET);
    }
}
