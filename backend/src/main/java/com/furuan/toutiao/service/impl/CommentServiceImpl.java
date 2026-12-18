package com.furuan.toutiao.service.impl;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.CommentAddRequest;
import com.furuan.toutiao.dto.CommentMineRow;
import com.furuan.toutiao.dto.CommentQueryRow;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.entity.Comment;
import com.furuan.toutiao.entity.News;
import com.furuan.toutiao.entity.User;
import com.furuan.toutiao.mapper.CommentMapper;
import com.furuan.toutiao.mapper.NewsMapper;
import com.furuan.toutiao.mapper.UserMapper;
import com.furuan.toutiao.service.CommentService;
import com.furuan.toutiao.vo.CommentAddVO;
import com.furuan.toutiao.vo.CommentListVO;
import com.furuan.toutiao.vo.CommentMineListVO;
import com.furuan.toutiao.vo.CommentMineVO;
import com.furuan.toutiao.vo.CommentStatusVO;
import com.furuan.toutiao.vo.CommentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 评论内容最大长度 */
    private static final int MAX_CONTENT_LENGTH = 500;

    /**
     * 敏感词常量列表：数据库没有敏感词表，按要求在代码内定义常见违规词，
     * 发表前做包含判断，命中只提示“评论包含敏感内容”，不暴露具体命中的词
     */
    private static final List<String> SENSITIVE_WORDS = List.of(
            "傻逼", "煞笔", "操你妈", "草泥马", "贱人", "去死",
            "卖淫", "嫖娼", "色情", "淫秽", "赌博", "毒品", "吸毒",
            "枪支", "炸药", "暴恐", "恐怖袭击", "反动", "法轮功",
            "诈骗", "传销", "代开发票", "办证",
            "代考", "替考", "考试作弊", "作弊", "枪手", "包过", "卖答案", "买答案",
            "fuck", "shit"
    );

    private final CommentMapper commentMapper;
    private final NewsMapper newsMapper;
    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommentAddVO add(CommentAddRequest request, String authorization) {
        // 登录校验：未携带 Token、Token 过期或签名无效统一 401
        LoginUser loginUser = jwtUtil.parseAuthorization(authorization);

        Long newsId = request.getNewsId();
        if (newsId == null || newsId <= 0) {
            throw new BusinessException(400, "新闻ID不正确");
        }

        // 内容先清理首尾空格，再按 1–500 字校验
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException(400, "评论内容不能为空");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(400, "评论内容不能超过 500 字");
        }

        // 敏感词校验：命中即拒绝，按 SRS 返回 422，提示语不得出现具体词
        if (containsSensitiveWord(content)) {
            throw new BusinessException(422, "评论包含不允许的内容");
        }

        LocalDateTime now = LocalDateTime.now();

        // 只有前台可见新闻（PUBLISHED 且已到发布时间）才允许评论
        News news = newsMapper.selectPublishedById(newsId, now);
        if (news == null) {
            throw new BusinessException(404, "新闻不存在或未发布");
        }

        // parentId 默认 0；非 0 时必须指向同新闻下的一级评论，避免出现二级以上回复
        Long parentId = request.getParentId() == null ? Comment.ROOT_PARENT_ID : request.getParentId();
        if (parentId < 0) {
            throw new BusinessException(400, "父评论ID不正确");
        }
        if (!Comment.ROOT_PARENT_ID.equals(parentId)) {
            Comment parent = commentMapper.selectById(parentId);
            boolean validParent = parent != null
                    && Comment.STATUS_NORMAL.equals(parent.getStatus())
                    && newsId.equals(parent.getNewsId())
                    && Comment.ROOT_PARENT_ID.equals(parent.getParentId());
            if (!validParent) {
                throw new BusinessException(400, "仅支持对一级评论进行回复");
            }
        }

        Comment comment = new Comment();
        comment.setNewsId(newsId);
        comment.setUserId(loginUser.getUserId());
        comment.setContent(content);
        comment.setParentId(parentId);
        // 评论直接发布、不进审核流程
        comment.setStatus(Comment.STATUS_NORMAL);
        comment.setCreateTime(now);
        comment.setUpdateTime(now);
        commentMapper.insert(comment);

        String nickname = resolveNickname(loginUser);
        long visibleCommentCount = commentMapper.countNormalByNewsId(newsId);
        return new CommentAddVO(
                comment.getId(),
                newsId,
                parentId,
                content,
                Comment.STATUS_NORMAL,
                loginUser.getUserId(),
                nickname,
                format(now),
                visibleCommentCount);
    }

    @Override
    public CommentListVO list(Long newsId, int page, int pageSize) {
        if (newsId == null || newsId <= 0) {
            throw new BusinessException(400, "新闻ID不正确");
        }
        if (page < 1) {
            throw new BusinessException(400, "page 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > 50) {
            throw new BusinessException(400, "pageSize 取值范围为 1–50");
        }

        LocalDateTime now = LocalDateTime.now();
        // 新闻不可见时直接 404，避免泄露未发布内容下的评论
        News news = newsMapper.selectPublishedById(newsId, now);
        if (news == null) {
            throw new BusinessException(404, "新闻不存在或未发布");
        }

        long total = commentMapper.countFirstLevel(newsId, now);
        long offset = (long) (page - 1) * pageSize;
        List<CommentQueryRow> rows = commentMapper.selectFirstLevelPage(newsId, now, offset, pageSize);

        List<CommentVO> list = new ArrayList<>(rows.size());
        Map<Long, CommentVO> index = new LinkedHashMap<>();
        for (CommentQueryRow row : rows) {
            CommentVO vo = toVO(row);
            vo.setReplies(new ArrayList<>());
            list.add(vo);
            index.put(vo.getCommentId(), vo);
        }

        // 一级评论分页后，一次性批量查询它们的回复，避免 N+1 查询
        if (!index.isEmpty()) {
            List<CommentQueryRow> replyRows = commentMapper.selectReplies(new ArrayList<>(index.keySet()));
            for (CommentQueryRow replyRow : replyRows) {
                CommentVO parent = index.get(replyRow.getParentId());
                if (parent != null) {
                    parent.getReplies().add(toVO(replyRow));
                }
            }
        }

        return new CommentListVO(list, total, page, pageSize);
    }

    @Override
    public CommentMineListVO mine(String authorization, int page, int pageSize) {
        LoginUser loginUser = jwtUtil.parseAuthorization(authorization);
        if (page < 1) {
            throw new BusinessException(400, "page 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > 50) {
            throw new BusinessException(400, "pageSize 取值范围为 1–50");
        }
        long offset = (long) (page - 1) * pageSize;
        List<CommentMineRow> rows = commentMapper.selectMinePage(loginUser.getUserId(), offset, pageSize);
        long total = commentMapper.countMine(loginUser.getUserId());
        List<CommentMineVO> list = new ArrayList<>(rows.size());
        for (CommentMineRow row : rows) {
            list.add(new CommentMineVO(
                    row.getCommentId(),
                    row.getNewsId(),
                    row.getNewsTitle(),
                    row.getCategoryId(),
                    row.getCategoryName(),
                    row.getParentId(),
                    row.getContent(),
                    row.getStatus(),
                    format(row.getCreateTime())));
        }
        return new CommentMineListVO(list, total, page, pageSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommentStatusVO delete(Long commentId, String authorization) {
        LoginUser loginUser = jwtUtil.parseAuthorization(authorization);
        if (commentId == null || commentId <= 0) {
            throw new BusinessException(400, "评论ID不正确");
        }
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || !Comment.STATUS_NORMAL.equals(comment.getStatus())) {
            throw new BusinessException(404, "评论不存在或已删除");
        }
        // 本人可删除自己的评论，管理员/审核员可按治理权限删除
        boolean owner = loginUser.getUserId() != null && loginUser.getUserId().equals(comment.getUserId());
        boolean moderator = "ADMIN".equals(loginUser.getRole()) || "AUDITOR".equals(loginUser.getRole());
        if (!owner && !moderator) {
            throw new BusinessException(403, "只能删除本人评论");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = commentMapper.softDelete(commentId, now);
        if (updated == 0) {
            throw new BusinessException(409, "评论已删除，请勿重复操作");
        }
        // 删除一级评论时同步逻辑删除其下回复，避免残留孤立回复
        if (Comment.ROOT_PARENT_ID.equals(comment.getParentId())) {
            commentMapper.softDeleteReplies(commentId, now);
        }
        return new CommentStatusVO(commentId, Comment.STATUS_DELETED);
    }

    /**
     * 敏感词包含判断：统一转小写，兼容英文词大小写，命中不返回具体词
     */
    private boolean containsSensitiveWord(String content) {
        String lower = content.toLowerCase(Locale.ROOT);
        for (String word : SENSITIVE_WORDS) {
            if (lower.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private String resolveNickname(LoginUser loginUser) {
        User user = userMapper.selectById(loginUser.getUserId());
        if (user != null && user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }
        return loginUser.getUsername();
    }

    private CommentVO toVO(CommentQueryRow row) {
        CommentVO vo = new CommentVO();
        vo.setCommentId(row.getCommentId());
        vo.setParentId(row.getParentId());
        vo.setContent(row.getContent());
        vo.setUserId(row.getUserId());
        vo.setNickname(row.getNickname());
        vo.setCreateTime(format(row.getCreateTime()));
        return vo;
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).format(ISO_OFFSET);
    }
}
