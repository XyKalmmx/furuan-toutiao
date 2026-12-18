package com.furuan.toutiao.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增栏目请求
 */
@Data
public class CategoryAddRequest {

    @NotBlank(message = "栏目名称不能为空")
    @Size(min = 2, max = 50, message = "栏目名称需为 2–50 字")
    private String name;

    /** 排序值，默认 0，数字越小越靠前 */
    @Min(value = 0, message = "排序值不能小于 0")
    private Integer sortNo;

    /** ENABLED（默认）/ DISABLED */
    private String status;
}
