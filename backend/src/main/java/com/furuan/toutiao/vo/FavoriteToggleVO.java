package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 收藏切换返回：favorited 为切换后的当前收藏状态
 */
@Data
@AllArgsConstructor
public class FavoriteToggleVO {

    private Long favoriteId;

    private Long newsId;

    /** true = 已收藏，false = 已取消收藏 */
    private boolean favorited;

    /** 最近一次收藏/取消时间，ISO 8601 带 +08:00 */
    private String favoriteTime;
}
