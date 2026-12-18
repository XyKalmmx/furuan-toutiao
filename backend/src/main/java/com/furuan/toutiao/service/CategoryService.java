package com.furuan.toutiao.service;

import com.furuan.toutiao.dto.CategoryAddRequest;
import com.furuan.toutiao.dto.CategoryUpdateRequest;
import com.furuan.toutiao.vo.CategoryDeleteVO;
import com.furuan.toutiao.vo.CategoryListVO;
import com.furuan.toutiao.vo.CategoryVO;

public interface CategoryService {

    /**
     * 栏目列表：默认只返回 ENABLED；includeDisabled=true 仅管理员可用
     */
    CategoryListVO list(boolean includeDisabled, String authorization);

    /**
     * 新增栏目：仅管理员
     */
    CategoryVO add(CategoryAddRequest request, String authorization);

    /**
     * 修改栏目：仅管理员，至少提交一个字段
     */
    CategoryVO update(Long categoryId, CategoryUpdateRequest request, String authorization);

    /**
     * 删除栏目：仅管理员，栏目下新闻数必须为 0
     */
    CategoryDeleteVO delete(Long categoryId, String authorization);
}
