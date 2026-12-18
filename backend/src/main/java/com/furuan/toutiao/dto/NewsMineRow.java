package com.furuan.toutiao.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * “我的投稿”联表查询结果：驳回原因来自 audit_record 最近一条 REJECTED 记录
 */
@Data
public class NewsMineRow {

    private Long newsId;

    private String title;

    private String status;

    /** 提交时间：实际表无 submit_time，取 update_time（状态流转时间） */
    private LocalDateTime submitTime;

    /** 驳回原因：最近一次审核结果为 REJECTED 的审核意见，未驳回时为 null */
    private String rejectReason;

    private LocalDateTime createTime;
}
