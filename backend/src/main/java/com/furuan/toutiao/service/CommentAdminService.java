package com.furuan.toutiao.service;

import com.furuan.toutiao.vo.AdminCommentListVO;
import com.furuan.toutiao.vo.CommentStatusVO;

/**
 * 后台评论治理：仅 ADMIN / AUDITOR 可用
 */
public interface CommentAdminService {

    /**
     * 后台评论分页列表：查全部状态，支持 newsId / userId / status 筛选
     */
    AdminCommentListVO list(Long newsId, Long userId, String status, int page, int pageSize, String authorization);

    /**
     * 删除评论：逻辑删除，status 改为 DELETED，不物理删除
     */
    CommentStatusVO delete(Long commentId, String authorization);

    /**
     * 屏蔽评论：comment 表无独立 BLOCKED 状态，status 改为 DELETED
     */
    CommentStatusVO block(Long commentId, String authorization);
}
