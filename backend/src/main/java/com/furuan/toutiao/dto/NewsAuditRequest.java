package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审核新闻请求
 */
@Data
public class NewsAuditRequest {

    /** APPROVED / REJECTED */
    @NotBlank(message = "请选择审核结论")
    private String auditResult;

    /** 审核意见：驳回时必填且不少于 10 字 */
    @Size(max = 500, message = "审核意见不能超过 500 个字符")
    private String opinion;
}
