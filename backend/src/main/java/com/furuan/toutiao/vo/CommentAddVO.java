package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 发表评论返回
 */
@Data
@AllArgsConstructor
public class CommentAddVO {

    private Long commentId;

    private Long newsId;

    private Long parentId;

    private String content;

    /** 直接发布，固定为 NORMAL */
    private String status;

    private Long userId;

    private String nickname;

    /** 评论时间，ISO 8601 带 +08:00 */
    private String createTime;

    /** 该新闻下全部可见评论数（含回复） */
    private long visibleCommentCount;
}
