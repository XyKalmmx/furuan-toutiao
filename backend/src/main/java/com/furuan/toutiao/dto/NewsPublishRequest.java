package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发布新闻请求
 */
@Data
public class NewsPublishRequest {

    /** 发布方式：当前支持 IMMEDIATE（立即发布） */
    @NotBlank(message = "请选择发布方式")
    private String publishMode;
}
