package com.furuan.toutiao.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台评论列表查询结果：comment 表无昵称，昵称来自 user 表
 */
@Data
public class AdminCommentRow {

    private Long commentId;

    private Long newsId;

    private Long userId;

    private String nickname;

    private String content;

    /** NORMAL / DELETED */
    private String status;

    private LocalDateTime createTime;
}
