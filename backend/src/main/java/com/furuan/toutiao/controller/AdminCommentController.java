package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.service.CommentAdminService;
import com.furuan.toutiao.vo.AdminCommentListVO;
import com.furuan.toutiao.vo.CommentStatusVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台评论治理接口：仅 ADMIN / AUDITOR
 */
@RestController
@RequestMapping("/api/admin/comments")
@RequiredArgsConstructor
public class AdminCommentController {

    private final CommentAdminService commentAdminService;

    /**
     * 后台评论列表：分页查全部状态，支持 newsId / userId / status 筛选
     */
    @GetMapping
    public Result<AdminCommentListVO> list(@RequestParam(required = false) Long newsId,
                                           @RequestParam(required = false) Long userId,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int pageSize,
                                           @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok(commentAdminService.list(newsId, userId, status, page, pageSize, authorization));
    }

    /**
     * 删除评论：逻辑删除，status 改为 DELETED
     */
    @DeleteMapping("/{id}")
    public Result<CommentStatusVO> delete(@PathVariable Long id,
                                          @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok("评论已删除", commentAdminService.delete(id, authorization));
    }

    /**
     * 屏蔽评论：comment 表无独立 BLOCKED 状态，status 改为 DELETED
     */
    @PutMapping("/{id}/block")
    public Result<CommentStatusVO> block(@PathVariable Long id,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok("评论已屏蔽", commentAdminService.block(id, authorization));
    }
}
