package com.furuan.toutiao.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 栏目列表返回
 */
@Data
@AllArgsConstructor
public class CategoryListVO {

    private List<CategoryVO> list;
}
