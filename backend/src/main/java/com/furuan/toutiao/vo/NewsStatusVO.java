package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 新闻状态变更返回（提交审核、下架）
 */
@Data
@AllArgsConstructor
public class NewsStatusVO {

    private Long newsId;

    private String status;
}
