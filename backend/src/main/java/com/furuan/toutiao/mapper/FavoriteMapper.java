package com.furuan.toutiao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.furuan.toutiao.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {

    /**
     * 查询当前用户对指定新闻的收藏记录（唯一索引 user_id + news_id 保证最多一条）
     */
    @Select("SELECT id, user_id, news_id, status, create_time, update_time "
            + "FROM favorite WHERE user_id = #{userId} AND news_id = #{newsId} LIMIT 1")
    Favorite selectByUserAndNews(@Param("userId") Long userId, @Param("newsId") Long newsId);

    /**
     * 条件更新：仅 ACTIVE 可改为 CANCELED，用状态条件保证并发下不会重复切换
     */
    @Update("UPDATE favorite SET status = 'CANCELED', update_time = #{updateTime} "
            + "WHERE user_id = #{userId} AND news_id = #{newsId} AND status = 'ACTIVE'")
    int cancelActive(@Param("userId") Long userId,
                     @Param("newsId") Long newsId,
                     @Param("updateTime") LocalDateTime updateTime);

    /**
     * 条件更新：已取消的记录重新置为 ACTIVE，避免重复插入
     */
    @Update("UPDATE favorite SET status = 'ACTIVE', update_time = #{updateTime} "
            + "WHERE user_id = #{userId} AND news_id = #{newsId} AND status = 'CANCELED'")
    int activateCanceled(@Param("userId") Long userId,
                         @Param("newsId") Long newsId,
                         @Param("updateTime") LocalDateTime updateTime);
}
