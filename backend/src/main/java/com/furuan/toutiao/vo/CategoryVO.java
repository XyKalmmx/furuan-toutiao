package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 栏目信息
 */
@Data
@AllArgsConstructor
public class CategoryVO {

    private Long categoryId;

    private String name;

    private Integer sortNo;

    /** ENABLED / DISABLED */
    private String status;

    /** 创建时间，ISO 8601 带 +08:00 */
    private String createTime;

    /** 更新时间，ISO 8601 带 +08:00 */
    private String updateTime;
}
