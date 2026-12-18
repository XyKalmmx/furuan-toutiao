package com.furuan.toutiao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 栏目表 category
 */
@Data
@TableName("category")
public class Category {

    /** 显示：前台导航可见 */
    public static final String STATUS_ENABLED = "ENABLED";

    /** 隐藏：前台导航不可见 */
    public static final String STATUS_DISABLED = "DISABLED";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 栏目名称 */
    private String name;

    /** 排序值，数字越小越靠前 */
    private Integer sortNo;

    /** ENABLED / DISABLED */
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
