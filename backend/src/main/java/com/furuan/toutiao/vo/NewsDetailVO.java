package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 新闻详情返回
 */
@Data
@AllArgsConstructor
public class NewsDetailVO {

    private Long newsId;

    private String status;

    private String title;

    private String summary;

    /** 富文本正文 */
    private String content;

    private String coverUrl;

    private Long categoryId;

    private String author;

    /** 发布时间，ISO 8601 带 +08:00 */
    private String publishTime;

    /** 创建时间，ISO 8601 带 +08:00 */
    private String createTime;

    /** 真实阅读量：本次详情请求累加后的值（同一读者同一自然日不重复累加） */
    private Long viewCount;

    /** 可见评论数（含回复，仅统计 NORMAL） */
    private Long commentCount;
}
