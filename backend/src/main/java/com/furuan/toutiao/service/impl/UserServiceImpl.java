package com.furuan.toutiao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.LoginRequest;
import com.furuan.toutiao.dto.AdminUserCreateRequest;
import com.furuan.toutiao.dto.RegisterRequest;
import com.furuan.toutiao.dto.StaffRegisterRequest;
import com.furuan.toutiao.entity.User;
import com.furuan.toutiao.mapper.UserMapper;
import com.furuan.toutiao.service.UserService;
import com.furuan.toutiao.vo.LoginVO;
import com.furuan.toutiao.vo.RegisterVO;
import com.furuan.toutiao.vo.UserInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 连续输错密码上限，达到后锁定账号 */
    private static final int MAX_LOGIN_FAILURES = 5;
    /** 账号锁定时长（分钟） */
    private static final long LOCK_MINUTES = 15;

    /**
     * 登录失败计数与锁定状态（按账号维度）。
     * 单机内存实现，服务重启后锁定状态清零，满足当前单实例部署场景。
     */
    private static final Map<String, LoginAttempt> LOGIN_ATTEMPTS = new ConcurrentHashMap<>();

    /** 单个账号的失败次数与锁定截止时间 */
    private static final class LoginAttempt {
        private int failures;
        private long lockedUntil;
    }

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterVO register(RegisterRequest request) {
        return createUser(request.getUsername(), request.getPassword(), request.getNickname(),
                request.getPhone(), request.getEmail(), "USER");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterVO registerStaff(StaffRegisterRequest request, boolean localRequest) {
        // 已有管理员后，后台自助注册入口关闭，新账号统一由管理员创建
        Long adminCount = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getRole, "ADMIN"));
        if (adminCount != null && adminCount > 0) {
            throw new BusinessException(403, "后台自助注册入口已关闭，请联系管理员创建账号");
        }
        // 首次初始化只允许本机操作，避免远程创建后台账号
        if (!localRequest) {
            throw new BusinessException(403, "仅本机可初始化后台账号");
        }
        return createUser(request.getUsername(), request.getPassword(), request.getNickname(),
                null, null, request.getRole());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterVO createUserByAdmin(AdminUserCreateRequest request) {
        return createUser(request.getUsername(), request.getPassword(), request.getNickname(),
                null, null, request.getRole());
    }

    /**
     * 创建账号：C 端注册与后台账号注册共用，role 由调用方决定
     */
    private RegisterVO createUser(String rawUsername, String rawPassword, String rawNickname,
                                  String rawPhone, String rawEmail, String role) {
        String username = rawUsername.trim();
        if (countByUsername(username) > 0) {
            throw new BusinessException(409, "用户名已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(username);
        // 密码只保存 BCrypt 密文，严禁明文入库
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(resolveNickname(rawNickname, username));
        user.setPhone(normalize(rawPhone));
        user.setEmail(normalize(rawEmail));
        user.setRole(role);
        user.setStatus("ENABLED");
        user.setCreateTime(now);
        user.setUpdateTime(now);

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册时由数据库唯一索引兜底
            throw new BusinessException(409, "用户名已存在");
        }

        String createdAt = now.atZone(ZONE).format(ISO_OFFSET);
        return new RegisterVO(user.getId(), user.getUsername(), user.getNickname(), user.getRole(), createdAt);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        String username = request.getUsername().trim();
        // 先判断是否处于锁定期，锁定期间即使密码正确也返回 423
        checkLocked(username);

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));

        // 账号不存在与密码错误统一提示，避免暴露账号是否存在
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            // 记录连续失败次数，第 5 次失败后进入 15 分钟锁定
            recordLoginFailure(username);
            throw new BusinessException(401, "用户名或密码错误");
        }

        // 停用账号不允许登录（密码校验通过后再判断，避免泄露账号状态）
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BusinessException(403, "账号已停用");
        }

        // 登录成功清除该账号的失败计数与锁定状态
        LOGIN_ATTEMPTS.remove(username);

        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole());
        UserInfo userInfo = new UserInfo(user.getId(), user.getUsername(), user.getNickname(), null, user.getRole());
        return new LoginVO(token, "Bearer", jwtUtil.getExpireSeconds(), userInfo);
    }

    /**
     * 校验账号是否处于登录锁定期；锁定到期后自动清除旧记录
     */
    private void checkLocked(String username) {
        LoginAttempt attempt = LOGIN_ATTEMPTS.get(username);
        if (attempt == null) {
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (attempt) {
            if (attempt.lockedUntil > now) {
                throw new BusinessException(423, "连续输错 5 次，账号已锁定 15 分钟");
            }
            if (attempt.lockedUntil > 0 && attempt.lockedUntil <= now) {
                // 锁定已到期，重置失败次数，允许重新尝试
                LOGIN_ATTEMPTS.remove(username);
            }
        }
    }

    /**
     * 记录一次登录失败；连续失败达到 5 次时锁定 15 分钟
     */
    private void recordLoginFailure(String username) {
        LoginAttempt attempt = LOGIN_ATTEMPTS.computeIfAbsent(username, key -> new LoginAttempt());
        synchronized (attempt) {
            attempt.failures++;
            if (attempt.failures >= MAX_LOGIN_FAILURES) {
                attempt.lockedUntil = System.currentTimeMillis() + LOCK_MINUTES * 60 * 1000L;
            }
        }
    }

    private long countByUsername(String username) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        return count == null ? 0 : count;
    }

    private String resolveNickname(String nickname, String username) {
        return nickname == null || nickname.isBlank() ? username : nickname.trim();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
