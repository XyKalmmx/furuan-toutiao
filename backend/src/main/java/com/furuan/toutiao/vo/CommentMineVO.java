package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 我的评论列表项
 */
@Data
@AllArgsConstructor
public class CommentMineVO {

    private Long commentId;

    private Long newsId;

    private String newsTitle;

    private Long categoryId;

    private String categoryName;

    private Long parentId;

    private String content;

    private String status;

    /** 发表时间，ISO 8601 带 +08:00 */
    private String createTime;
}
