package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 删除栏目返回
 */
@Data
@AllArgsConstructor
public class CategoryDeleteVO {

    private Long categoryId;

    private boolean deleted;
}
