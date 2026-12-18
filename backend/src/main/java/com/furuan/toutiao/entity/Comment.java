package com.furuan.toutiao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论表 comment
 * 表内没有昵称、头像字段，列表展示所需的昵称需联 user 表查询
 */
@Data
@TableName("comment")
public class Comment {

    /** 正常：前台可见 */
    public static final String STATUS_NORMAL = "NORMAL";

    /** 已删除：软删除，前台不可见 */
    public static final String STATUS_DELETED = "DELETED";

    /** 一级评论的父评论 ID */
    public static final Long ROOT_PARENT_ID = 0L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属新闻 ID */
    private Long newsId;

    /** 评论人 ID */
    private Long userId;

    /** 评论内容，不超过 500 字 */
    private String content;

    /** 父评论 ID，0 表示一级评论，仅支持一级回复 */
    private Long parentId;

    /** NORMAL / DELETED */
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
