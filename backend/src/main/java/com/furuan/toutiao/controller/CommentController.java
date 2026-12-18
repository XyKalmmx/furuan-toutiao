package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.dto.CommentAddRequest;
import com.furuan.toutiao.service.CommentService;
import com.furuan.toutiao.vo.CommentAddVO;
import com.furuan.toutiao.vo.CommentListVO;
import com.furuan.toutiao.vo.CommentMineListVO;
import com.furuan.toutiao.vo.CommentStatusVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /**
     * 发表评论：登录 + 敏感词校验，发表后直接可见
     */
    @PostMapping("/add")
    public Result<CommentAddVO> add(@RequestHeader(value = "Authorization", required = false) String authorization,
                                    @Valid @RequestBody CommentAddRequest request) {
        return Result.ok("评论已发布", commentService.add(request, authorization));
    }

    /**
     * 新闻评论列表：按一级评论分页，只返回正常评论
     */
    @GetMapping("/list/{newsId}")
    public Result<CommentListVO> list(@PathVariable Long newsId,
                                      @RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(commentService.list(newsId, page, pageSize));
    }

    /**
     * 我的评论：必须登录，返回本人正常评论
     */
    @GetMapping("/mine")
    public Result<CommentMineListVO> mine(@RequestHeader(value = "Authorization", required = false) String authorization,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(commentService.mine(authorization, page, pageSize));
    }

    /**
     * 删除本人评论：逻辑删除，本人或管理员/审核员可操作
     */
    @DeleteMapping("/{id}")
    public Result<CommentStatusVO> delete(@PathVariable Long id,
                                          @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok("评论已删除", commentService.delete(id, authorization));
    }
}
