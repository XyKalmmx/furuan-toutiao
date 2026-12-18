package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 审核结果返回
 */
@Data
@AllArgsConstructor
public class NewsAuditVO {

    private Long newsId;

    /** APPROVED / REJECTED */
    private String auditResult;

    /** 审核后的新闻状态：APPROVED / REJECTED */
    private String status;

    /** 审核意见（原样回显，驳回原因必填） */
    private String opinion;
}
