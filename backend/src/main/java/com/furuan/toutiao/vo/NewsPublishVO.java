package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 发布新闻返回
 */
@Data
@AllArgsConstructor
public class NewsPublishVO {

    private Long newsId;

    /** 发布后的新闻状态：PUBLISHED */
    private String status;

    /** 发布方式：IMMEDIATE */
    private String publishMode;

    /** 发布时间，ISO 8601 带 +08:00 */
    private String publishTime;

    /** 操作人 ID */
    private Long operatorId;

    /** 操作人用户名 */
    private String operatorName;

    /** 操作时间，ISO 8601 带 +08:00 */
    private String operationTime;
}
