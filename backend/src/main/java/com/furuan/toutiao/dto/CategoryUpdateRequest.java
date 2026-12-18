package com.furuan.toutiao.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改栏目请求，至少提交一个字段
 */
@Data
public class CategoryUpdateRequest {

    @Size(min = 2, max = 50, message = "栏目名称需为 2–50 字")
    private String name;

    @Min(value = 0, message = "排序值不能小于 0")
    private Integer sortNo;

    /** ENABLED / DISABLED */
    private String status;
}
