package com.furuan.toutiao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏表 favorite
 * 同一用户与同一新闻只保留一条记录，通过 status 在收藏/取消之间切换
 */
@Data
@TableName("favorite")
public class Favorite {

    /** 已收藏 */
    public static final String STATUS_ACTIVE = "ACTIVE";

    /** 已取消收藏 */
    public static final String STATUS_CANCELED = "CANCELED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long newsId;

    /** ACTIVE / CANCELED */
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
