package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 发布新闻（草稿）返回
 */
@Data
@AllArgsConstructor
public class NewsAddVO {

    private Long newsId;

    private String status;

    /** 创建时间，ISO 8601 带 +08:00 */
    private String createTime;
}
