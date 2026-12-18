package com.furuan.toutiao.mapper;

import com.furuan.toutiao.vo.DashboardVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 管理看板聚合查询，一条 SQL 多子查询完成全部 COUNT
 */
@Mapper
public interface DashboardMapper {

    /**
     * 聚合统计口径：
     * 1. today_published_count：news 中 status=PUBLISHED 且 DATE(publish_time)=CURDATE()
     * 2. pending_audit_count：news 中 status=PENDING
     * 3. published_news_total：news 中 status=PUBLISHED 的 COUNT(*)（保留字段兼容）
     * 4. user_total：user 中 status=ENABLED
     * 5. comment_total：comment 中 status=NORMAL
     * 6. total_view_count：news 表 view_count 求和，作为“总阅读量”
     */
    @Select("""
            SELECT
                (SELECT COUNT(1) FROM news WHERE status = 'PUBLISHED' AND DATE(publish_time) = CURDATE()) AS today_published_count,
                (SELECT COUNT(1) FROM news WHERE status = 'PENDING') AS pending_audit_count,
                (SELECT COUNT(1) FROM news WHERE status = 'PUBLISHED') AS published_news_total,
                (SELECT COUNT(1) FROM `user` WHERE status = 'ENABLED') AS user_total,
                (SELECT COUNT(1) FROM `comment` WHERE status = 'NORMAL') AS comment_total,
                (SELECT COALESCE(SUM(view_count), 0) FROM news) AS total_view_count
            """)
    DashboardVO selectStats();
}
