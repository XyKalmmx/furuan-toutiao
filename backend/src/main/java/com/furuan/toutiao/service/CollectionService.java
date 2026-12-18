package com.furuan.toutiao.service;

import com.furuan.toutiao.dto.CollectionToggleRequest;
import com.furuan.toutiao.vo.FavoriteToggleVO;

public interface CollectionService {

    /**
     * 收藏/取消收藏切换：同一用户同一新闻幂等，只保留一条记录
     */
    FavoriteToggleVO toggle(CollectionToggleRequest request, String authorization);
}
