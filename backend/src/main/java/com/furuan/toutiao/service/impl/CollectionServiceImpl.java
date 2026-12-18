package com.furuan.toutiao.service.impl;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.CollectionToggleRequest;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.entity.Favorite;
import com.furuan.toutiao.entity.News;
import com.furuan.toutiao.mapper.FavoriteMapper;
import com.furuan.toutiao.mapper.NewsMapper;
import com.furuan.toutiao.service.CollectionService;
import com.furuan.toutiao.vo.FavoriteToggleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class CollectionServiceImpl implements CollectionService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final FavoriteMapper favoriteMapper;
    private final NewsMapper newsMapper;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FavoriteToggleVO toggle(CollectionToggleRequest request, String authorization) {
        LoginUser loginUser = jwtUtil.parseAuthorization(authorization);
        Long userId = loginUser.getUserId();

        Long newsId = request.getNewsId();
        if (newsId == null || newsId <= 0) {
            throw new BusinessException(400, "新闻ID不正确");
        }

        LocalDateTime now = LocalDateTime.now();
        // 只允许收藏前台可见新闻
        News news = newsMapper.selectPublishedById(newsId, now);
        if (news == null) {
            throw new BusinessException(404, "新闻不存在或未发布");
        }

        // 幂等切换：先按 user_id + news_id 查询；ACTIVE -> CANCELED，否则 -> ACTIVE
        Favorite favorite = favoriteMapper.selectByUserAndNews(userId, newsId);
        if (favorite != null && Favorite.STATUS_ACTIVE.equals(favorite.getStatus())) {
            // 条件更新仅对 ACTIVE 生效，并发下不会重复切换
            favoriteMapper.cancelActive(userId, newsId, now);
        } else if (favorite != null) {
            // 已存在但处于 CANCELED，条件更新重新置为 ACTIVE，不新增记录
            favoriteMapper.activateCanceled(userId, newsId, now);
        } else {
            // 无记录时插入；并发插入由 (user_id, news_id) 唯一索引兜底，冲突则改为条件更新
            Favorite toInsert = new Favorite();
            toInsert.setUserId(userId);
            toInsert.setNewsId(newsId);
            toInsert.setStatus(Favorite.STATUS_ACTIVE);
            toInsert.setCreateTime(now);
            toInsert.setUpdateTime(now);
            try {
                favoriteMapper.insert(toInsert);
            } catch (DuplicateKeyException e) {
                favoriteMapper.activateCanceled(userId, newsId, now);
            }
        }

        // 统一重查数据库中的最终记录，保证返回的是切换后的真实状态
        favorite = favoriteMapper.selectByUserAndNews(userId, newsId);
        boolean favorited = favorite != null && Favorite.STATUS_ACTIVE.equals(favorite.getStatus());
        LocalDateTime time = favorite == null ? now : favorite.getUpdateTime();
        return new FavoriteToggleVO(
                favorite == null ? null : favorite.getId(),
                newsId,
                favorited,
                format(time));
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).format(ISO_OFFSET);
    }
}
