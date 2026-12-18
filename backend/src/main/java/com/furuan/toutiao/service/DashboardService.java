package com.furuan.toutiao.service;

import com.furuan.toutiao.vo.DashboardVO;

public interface DashboardService {

    /**
     * 管理看板聚合统计：仅管理员
     */
    DashboardVO dashboard(String authorization);
}
