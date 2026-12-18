package com.furuan.toutiao.vo;

import lombok.Data;

import java.util.List;

/**
 * 评论列表项
 */
@Data
public class CommentVO {

    private Long commentId;

    private Long parentId;

    private String content;

    private Long userId;

    /** 联 user 表得到的昵称 */
    private String nickname;

    /** 评论时间，ISO 8601 带 +08:00 */
    private String createTime;

    /** 一级评论下的一级回复，回复项该字段为空 */
    private List<CommentVO> replies;
}
