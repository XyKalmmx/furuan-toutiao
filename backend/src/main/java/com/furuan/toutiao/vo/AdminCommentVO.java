package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 后台评论列表项（含全部状态）
 */
@Data
@AllArgsConstructor
public class AdminCommentVO {

    private Long commentId;

    private Long newsId;

    private Long userId;

    private String nickname;

    private String content;

    /** NORMAL / DELETED */
    private String status;

    /** 评论时间，ISO 8601 带 +08:00 */
    private String createTime;
}
