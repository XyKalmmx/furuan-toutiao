package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * “我的投稿”列表项
 */
@Data
@AllArgsConstructor
public class NewsMineVO {

    private Long newsId;

    private String title;

    private String status;

    /** 提交时间，ISO 8601 带 +08:00 */
    private String submitTime;

    /** 驳回原因，未驳回时为 null */
    private String rejectReason;

    /** 创建时间，ISO 8601 带 +08:00 */
    private String createTime;
}
