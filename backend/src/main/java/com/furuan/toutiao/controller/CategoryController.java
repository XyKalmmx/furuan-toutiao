package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.dto.CategoryAddRequest;
import com.furuan.toutiao.dto.CategoryUpdateRequest;
import com.furuan.toutiao.service.CategoryService;
import com.furuan.toutiao.vo.CategoryDeleteVO;
import com.furuan.toutiao.vo.CategoryListVO;
import com.furuan.toutiao.vo.CategoryVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 栏目列表：默认只返回显示中栏目，includeDisabled=true 仅管理员可用
     */
    @GetMapping("/list")
    public Result<CategoryListVO> list(@RequestParam(defaultValue = "false") boolean includeDisabled,
                                       @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok(categoryService.list(includeDisabled, authorization));
    }

    /**
     * 新增栏目：仅管理员
     */
    @PostMapping("/add")
    public Result<CategoryVO> add(@RequestHeader(value = "Authorization", required = false) String authorization,
                                  @Valid @RequestBody CategoryAddRequest request) {
        return Result.ok("栏目创建成功", categoryService.add(request, authorization));
    }

    /**
     * 修改栏目：仅管理员
     */
    @PutMapping("/update/{id}")
    public Result<CategoryVO> update(@PathVariable Long id,
                                     @RequestHeader(value = "Authorization", required = false) String authorization,
                                     @Valid @RequestBody CategoryUpdateRequest request) {
        return Result.ok("栏目已更新", categoryService.update(id, request, authorization));
    }

    /**
     * 删除栏目：仅管理员，栏目下必须没有新闻
     */
    @DeleteMapping("/delete/{id}")
    public Result<CategoryDeleteVO> delete(@PathVariable Long id,
                                           @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok("栏目已删除", categoryService.delete(id, authorization));
    }
}
