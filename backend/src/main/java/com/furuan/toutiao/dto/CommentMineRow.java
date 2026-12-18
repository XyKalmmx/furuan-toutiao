package com.furuan.toutiao.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 我的评论联表查询结果：关联新闻标题与栏目名称
 */
@Data
public class CommentMineRow {

    private Long commentId;

    private Long newsId;

    private String newsTitle;

    private Long categoryId;

    private String categoryName;

    private Long parentId;

    private String content;

    private String status;

    private LocalDateTime createTime;
}
