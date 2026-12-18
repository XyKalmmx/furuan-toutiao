package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发布新闻（草稿）请求
 */
@Data
public class NewsAddRequest {

    @NotBlank(message = "请填写新闻标题")
    @Size(max = 100, message = "标题不能超过 100 个字符")
    private String title;

    @Size(max = 255, message = "摘要不能超过 255 个字符")
    private String summary;

    @NotBlank(message = "请填写新闻正文")
    private String content;

    @Size(max = 500, message = "封面地址不能超过 500 个字符")
    private String coverUrl;

    @NotNull(message = "请选择所属栏目")
    private Long categoryId;

    @Size(max = 50, message = "作者不能超过 50 个字符")
    private String author;
}
