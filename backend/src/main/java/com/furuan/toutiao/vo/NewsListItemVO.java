package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 新闻列表项
 */
@Data
@AllArgsConstructor
public class NewsListItemVO {

    private Long newsId;

    private String title;

    private String summary;

    private String coverUrl;

    private Long categoryId;

    private String author;

    /** 发布时间，ISO 8601 带 +08:00；未发布稿件为 null */
    private String publishTime;

    /** 稿件状态：B 端按 status 查询时用于区分 DRAFT/PENDING 等 */
    private String status;

    /** 浏览次数 */
    private Long viewCount;

    /** 可见评论数（含回复，仅统计 NORMAL） */
    private Long commentCount;
}
