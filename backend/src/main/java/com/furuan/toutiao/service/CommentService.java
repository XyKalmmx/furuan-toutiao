package com.furuan.toutiao.service;

import com.furuan.toutiao.dto.CommentAddRequest;
import com.furuan.toutiao.vo.CommentAddVO;
import com.furuan.toutiao.vo.CommentListVO;
import com.furuan.toutiao.vo.CommentMineListVO;
import com.furuan.toutiao.vo.CommentStatusVO;

public interface CommentService {

    /**
     * 发表评论：必须登录，内容需通过敏感词校验，发表后直接进入 NORMAL 状态
     */
    CommentAddVO add(CommentAddRequest request, String authorization);

    /**
     * 新闻评论分页列表：只返回 NORMAL 评论且新闻前台可见
     */
    CommentListVO list(Long newsId, int page, int pageSize);

    /**
     * 我的评论分页列表：必须登录，只返回本人 NORMAL 评论
     */
    CommentMineListVO mine(String authorization, int page, int pageSize);

    /**
     * 删除本人评论（逻辑删除）；本人可删，管理员/审核员也可治理删除
     */
    CommentStatusVO delete(Long commentId, String authorization);
}
