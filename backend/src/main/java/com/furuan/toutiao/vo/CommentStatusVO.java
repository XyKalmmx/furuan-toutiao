package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 评论治理结果：删除/屏蔽后统一为 DELETED（comment 表无独立 BLOCKED 状态）
 */
@Data
@AllArgsConstructor
public class CommentStatusVO {

    private Long commentId;

    private String status;
}
