package com.furuan.toutiao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 新闻表 news
 */
@Data
@TableName("news")
public class News {

    /** 草稿：已创建、未提交审核 */
    public static final String STATUS_DRAFT = "DRAFT";

    /** 待审核：已送审，等待审核结论 */
    public static final String STATUS_PENDING = "PENDING";

    /** 已驳回：审核未通过，等待修改后重新提交 */
    public static final String STATUS_REJECTED = "REJECTED";

    /** 审核通过：尚未发布 */
    public static final String STATUS_APPROVED = "APPROVED";

    /** 定时待发布 */
    public static final String STATUS_SCHEDULED = "SCHEDULED";

    /** 已发布：前台可见 */
    public static final String STATUS_PUBLISHED = "PUBLISHED";

    /** 已撤下：停止展示 */
    public static final String STATUS_TAKEN_DOWN = "TAKEN_DOWN";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String summary;

    private String content;

    private String coverUrl;

    private Long categoryId;

    private String author;

    /** 提交人 ID，关联 user.id；“我的投稿”按该字段过滤本人稿件 */
    private Long submitterId;

    /** DRAFT / PENDING / REJECTED / APPROVED / SCHEDULED / PUBLISHED / TAKEN_DOWN */
    private String status;

    private LocalDateTime publishTime;

    /** 真实阅读量：详情接口对已发布新闻原子累加 */
    private Long viewCount;

    /** 可见评论数：列表/详情查询时由 SQL 子查询统计，不是 news 表字段 */
    @TableField(exist = false)
    private Long commentCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
