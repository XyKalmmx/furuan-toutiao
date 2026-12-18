package com.furuan.toutiao.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论联表查询结果：comment 表本身没有昵称，昵称来自 user 表
 */
@Data
public class CommentQueryRow {

    private Long commentId;

    private Long parentId;

    private String content;

    private Long userId;

    /** 联 user 表得到的昵称 */
    private String nickname;

    private LocalDateTime createTime;
}
