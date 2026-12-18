package com.furuan.toutiao.vo;

import lombok.Data;

/**
 * 管理看板聚合数据
 */
@Data
public class DashboardVO {

    /** 今日发布量：news 中 status=PUBLISHED 且 DATE(publish_time)=CURDATE() */
    private long todayPublishedCount;

    /** 待审数：news 中 status=PENDING */
    private long pendingAuditCount;

    /**
     * 已发布新闻数：news 中 status=PUBLISHED 的 COUNT(*)
     * 说明：news 表没有 view_count 字段，因此不以“总阅读量”命名，改按已发布新闻数统计
     */
    private long publishedNewsTotal;

    /** 总用户数：user 中 status=ENABLED */
    private long userTotal;

    /** 总评论数：comment 中 status=NORMAL */
    private long commentTotal;

    /** 总阅读量：news 表 view_count 求和 */
    private long totalViewCount;
}
