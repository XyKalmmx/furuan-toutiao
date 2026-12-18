package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 发表评论请求
 */
@Data
public class CommentAddRequest {

    @NotNull(message = "请选择要评论的新闻")
    private Long newsId;

    /** 清理首尾空格后按 1–500 字校验，长度在业务层判断 */
    @NotBlank(message = "评论内容不能为空")
    private String content;

    /** 父评论 ID，默认 0 表示一级评论；非 0 时只能回复一级评论 */
    private Long parentId;
}
