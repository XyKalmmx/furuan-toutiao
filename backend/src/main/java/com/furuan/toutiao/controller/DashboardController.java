package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.service.DashboardService;
import com.furuan.toutiao.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 管理看板：仅管理员，返回聚合统计
     */
    @GetMapping("/dashboard")
    public Result<DashboardVO> dashboard(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok(dashboardService.dashboard(authorization));
    }
}
