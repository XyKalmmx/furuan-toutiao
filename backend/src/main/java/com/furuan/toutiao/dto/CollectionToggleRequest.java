package com.furuan.toutiao.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 收藏切换请求
 */
@Data
public class CollectionToggleRequest {

    @NotNull(message = "请选择要收藏的新闻")
    private Long newsId;
}
