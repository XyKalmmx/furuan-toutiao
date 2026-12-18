package com.furuan.toutiao.service.impl;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.AdminCommentRow;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.entity.Comment;
import com.furuan.toutiao.mapper.CommentMapper;
import com.furuan.toutiao.service.CommentAdminService;
import com.furuan.toutiao.vo.AdminCommentListVO;
import com.furuan.toutiao.vo.AdminCommentVO;
import com.furuan.toutiao.vo.CommentStatusVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CommentAdminServiceImpl implements CommentAdminService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 评论治理接口允许的角色 */
    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "AUDITOR");

    /** 可筛选的评论状态 */
    private static final Set<String> VALID_STATUSES = Set.of(
            Comment.STATUS_NORMAL, Comment.STATUS_DELETED);

    private final CommentMapper commentMapper;
    private final JwtUtil jwtUtil;

    @Override
    public AdminCommentListVO list(Long newsId, Long userId, String status, int page, int pageSize,
                                   String authorization) {
        requireAdminOrAuditor(authorization);

        if (page < 1) {
            throw new BusinessException(400, "page 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > 50) {
            throw new BusinessException(400, "pageSize 取值范围为 1–50");
        }
        if (newsId != null && newsId <= 0) {
            throw new BusinessException(400, "newsId 参数不正确");
        }
        if (userId != null && userId <= 0) {
            throw new BusinessException(400, "userId 参数不正确");
        }

        String statusFilter = normalizeStatus(status);
        long offset = (long) (page - 1) * pageSize;

        List<AdminCommentRow> rows = commentMapper.selectAdminPage(newsId, userId, statusFilter, offset, pageSize);
        long total = commentMapper.countAdminList(newsId, userId, statusFilter);

        List<AdminCommentVO> list = new ArrayList<>(rows.size());
        for (AdminCommentRow row : rows) {
            list.add(new AdminCommentVO(
                    row.getCommentId(),
                    row.getNewsId(),
                    row.getUserId(),
                    row.getNickname(),
                    row.getContent(),
                    row.getStatus(),
                    format(row.getCreateTime())));
        }
        return new AdminCommentListVO(list, total, page, pageSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommentStatusVO delete(Long commentId, String authorization) {
        return changeStatus(commentId, authorization, "评论已删除，不能重复删除");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommentStatusVO block(Long commentId, String authorization) {
        return changeStatus(commentId, authorization, "评论已屏蔽，不能重复屏蔽");
    }

    /**
     * 删除与屏蔽共用：comment 表只有 NORMAL / DELETED，两者都落 DELETED
     */
    private CommentStatusVO changeStatus(Long commentId, String authorization, String repeatedMessage) {
        requireAdminOrAuditor(authorization);

        if (commentId == null || commentId <= 0) {
            throw new BusinessException(400, "评论ID不正确");
        }

        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(404, "评论不存在");
        }
        if (Comment.STATUS_DELETED.equals(comment.getStatus())) {
            throw new BusinessException(409, repeatedMessage);
        }

        // 条件更新兜底并发：只有 NORMAL 才能改为 DELETED
        int rows = commentMapper.softDelete(commentId, LocalDateTime.now());
        if (rows == 0) {
            throw new BusinessException(409, "评论状态已变更，请刷新后重试");
        }
        return new CommentStatusVO(commentId, Comment.STATUS_DELETED);
    }

    /**
     * 评论治理仅管理员与审核员可用
     */
    private LoginUser requireAdminOrAuditor(String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        if (!ALLOWED_ROLES.contains(user.getRole())) {
            throw new BusinessException(403, "仅管理员或审核员可管理评论");
        }
        return user;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String value = status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(value)) {
            throw new BusinessException(400, "status 只能为 NORMAL 或 DELETED");
        }
        return value;
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).format(ISO_OFFSET);
    }
}
