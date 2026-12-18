package com.furuan.toutiao.service.impl;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.mapper.DashboardMapper;
import com.furuan.toutiao.service.DashboardService;
import com.furuan.toutiao.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final DashboardMapper dashboardMapper;
    private final JwtUtil jwtUtil;

    @Override
    public DashboardVO dashboard(String authorization) {
        // 看板仅管理员可访问，其他角色统一 403
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        if (!ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(403, "仅管理员可查看看板数据");
        }
        // 一条 SQL 多子查询完成全部 COUNT，避免多次往返数据库
        return dashboardMapper.selectStats();
    }
}
