package com.furuan.toutiao.service.impl;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.dto.NewsAddRequest;
import com.furuan.toutiao.dto.NewsAuditRequest;
import com.furuan.toutiao.dto.NewsMineRow;
import com.furuan.toutiao.dto.NewsPublishRequest;
import com.furuan.toutiao.entity.News;
import com.furuan.toutiao.mapper.NewsMapper;
import com.furuan.toutiao.service.NewsService;
import com.furuan.toutiao.vo.NewsAddVO;
import com.furuan.toutiao.vo.NewsAuditVO;
import com.furuan.toutiao.vo.NewsDetailVO;
import com.furuan.toutiao.vo.NewsListItemVO;
import com.furuan.toutiao.vo.NewsListVO;
import com.furuan.toutiao.vo.NewsMineListVO;
import com.furuan.toutiao.vo.NewsMineVO;
import com.furuan.toutiao.vo.NewsPublishVO;
import com.furuan.toutiao.vo.NewsStatusVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class NewsServiceImpl implements NewsService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 审核结论：通过 */
    private static final String AUDIT_APPROVED = "APPROVED";
    /** 审核结论：驳回 */
    private static final String AUDIT_REJECTED = "REJECTED";

    /** 发布方式：立即发布（定时发布 SCHEDULED 本期不实现） */
    private static final String PUBLISH_MODE_IMMEDIATE = "IMMEDIATE";

    /** 合法的新闻状态集合，status 查询参数与我的投稿筛选共用 */
    private static final Set<String> VALID_STATUSES = Set.of(
            News.STATUS_DRAFT,
            News.STATUS_PENDING,
            News.STATUS_REJECTED,
            News.STATUS_APPROVED,
            News.STATUS_SCHEDULED,
            News.STATUS_PUBLISHED,
            News.STATUS_TAKEN_DOWN);

    /** 排序方式：发布时间正序 */
    private static final String SORT_PUBLISH_TIME_ASC = "publishTime_asc";
    /** 排序方式：发布时间倒序（默认） */
    private static final String SORT_PUBLISH_TIME_DESC = "publishTime_desc";
    /** 排序方式：浏览量倒序（热门） */
    private static final String SORT_VIEW_COUNT_DESC = "viewCount_desc";

    /** 关键词最大长度 */
    private static final int MAX_KEYWORD_LENGTH = 50;

    /**
     * 阅读量按自然日去重：key = 新闻ID + 读者标识，value = 最近一次计数日期。
     * 登录用户按账号、游客按设备标识（缺省回退 IP）识别；单实例内存实现。
     */
    private static final Map<String, LocalDate> VIEW_DEDUP = new ConcurrentHashMap<>();
    /** 去重缓存清理阈值，避免长期运行无限增长 */
    private static final int VIEW_DEDUP_CLEAN_THRESHOLD = 20000;

    private final NewsMapper newsMapper;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NewsAddVO add(NewsAddRequest request, String authorization) {
        // 写操作必须携带有效 Token，缺失、过期、格式错误统一 401
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        // 写稿仅内容编辑与管理员可操作，普通用户/审核员越权创建返回 403
        if (!"EDITOR".equals(user.getRole()) && !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "仅内容编辑或管理员可创建稿件");
        }

        LocalDateTime now = LocalDateTime.now();
        News news = new News();
        news.setTitle(request.getTitle().trim());
        news.setSummary(normalize(request.getSummary()));
        news.setContent(request.getContent());
        news.setCoverUrl(normalize(request.getCoverUrl()));
        news.setCategoryId(request.getCategoryId());
        news.setAuthor(normalize(request.getAuthor()));
        // 记录提交人，供“我的投稿”按当前用户过滤本人稿件
        news.setSubmitterId(user.getUserId());
        // 新建稿件一律落在草稿状态，不能直接审核或发布
        news.setStatus(News.STATUS_DRAFT);
        news.setPublishTime(null);
        news.setCreateTime(now);
        news.setUpdateTime(now);
        newsMapper.insert(news);

        return new NewsAddVO(news.getId(), news.getStatus(), format(now));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NewsStatusVO submit(Long newsId, String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        // 提交审核仅内容编辑与管理员可操作，普通用户、审核员返回 403
        if (!"EDITOR".equals(user.getRole()) && !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "仅内容编辑或管理员可提交审核");
        }

        News news = getExisting(newsId);
        // 内容编辑只能提交本人稿件，管理员可代为提交
        if ("EDITOR".equals(user.getRole())
                && (news.getSubmitterId() == null || !news.getSubmitterId().equals(user.getUserId()))) {
            throw new BusinessException(403, "只能提交本人稿件");
        }
        // 状态机：只允许 DRAFT / REJECTED -> PENDING；PENDING 等其它状态一律 409
        if (!News.STATUS_DRAFT.equals(news.getStatus()) && !News.STATUS_REJECTED.equals(news.getStatus())) {
            throw new BusinessException(409, "当前状态不允许提交审核");
        }

        // 条件更新以状态作为并发保护，受影响行数为 0 说明状态已被他人改变
        int rows = newsMapper.submitForReview(newsId, LocalDateTime.now());
        if (rows == 0) {
            throw new BusinessException(409, "稿件状态已变更，请刷新后重试");
        }
        return new NewsStatusVO(newsId, News.STATUS_PENDING);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NewsAuditVO audit(Long newsId, NewsAuditRequest request, String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        // 审核权限：仅审核员与管理员，内容编辑（默认无审核权限）与普通用户一律 403
        if (!"AUDITOR".equals(user.getRole()) && !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "仅审核员或管理员可审核新闻");
        }

        String auditResult = request.getAuditResult() == null ? "" : request.getAuditResult().trim();
        if (!AUDIT_APPROVED.equals(auditResult) && !AUDIT_REJECTED.equals(auditResult)) {
            throw new BusinessException(400, "审核结论只能为 APPROVED 或 REJECTED");
        }
        String opinion = normalize(request.getOpinion());
        // 驳回必须填写原因，且不少于 10 字
        if (AUDIT_REJECTED.equals(auditResult) && (opinion == null || opinion.length() < 10)) {
            throw new BusinessException(400, "驳回时必须填写不少于 10 字的原因");
        }

        News news = getExisting(newsId);
        // 默认不允许审核本人提交的稿件，保证审核独立性
        if (user.getUserId() != null && user.getUserId().equals(news.getSubmitterId())) {
            throw new BusinessException(403, "提交人不得审核本人稿件");
        }
        // 状态机：只有 PENDING 可以审核
        if (!News.STATUS_PENDING.equals(news.getStatus())) {
            throw new BusinessException(409, "当前状态不是待审核，不能执行审核");
        }

        // 审核通过只到 APPROVED，等待管理员发布；绝不在审核接口写 publishTime 或改成 PUBLISHED
        String targetStatus = AUDIT_APPROVED.equals(auditResult) ? News.STATUS_APPROVED : News.STATUS_REJECTED;
        LocalDateTime now = LocalDateTime.now();
        int rows = newsMapper.audit(newsId, targetStatus, now);
        if (rows == 0) {
            throw new BusinessException(409, "稿件状态已变更，请刷新后重试");
        }
        // 审核留痕只增不改：驳回原因随后可在“我的投稿”中展示
        newsMapper.insertAuditRecord(newsId, user.getUserId(), auditResult, opinion, now);
        return new NewsAuditVO(newsId, auditResult, targetStatus, opinion);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NewsPublishVO publish(Long newsId, NewsPublishRequest request, String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        // 发布权限：仅管理员，内容编辑、审核员、普通用户一律 403
        if (!"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "仅管理员可发布新闻");
        }

        String publishMode = request.getPublishMode() == null ? "" : request.getPublishMode().trim();
        // 当前版本只实现立即发布，定时发布暂不支持
        if (!PUBLISH_MODE_IMMEDIATE.equals(publishMode)) {
            throw new BusinessException(400, "发布方式只能为 IMMEDIATE");
        }

        News news = getExisting(newsId);
        // 状态机：只有审核通过的稿件可以发布
        if (!News.STATUS_APPROVED.equals(news.getStatus())) {
            throw new BusinessException(409, "当前状态不允许发布，仅审核通过新闻可发布");
        }

        LocalDateTime now = LocalDateTime.now();
        int rows = newsMapper.publish(newsId, now);
        if (rows == 0) {
            throw new BusinessException(409, "稿件状态已变更，请刷新后重试");
        }
        return new NewsPublishVO(newsId, News.STATUS_PUBLISHED, publishMode, format(now),
                user.getUserId(), user.getUsername(), format(now));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NewsStatusVO offline(Long newsId, String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        // 下架仅管理员可操作
        if (!"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "仅管理员可下架新闻");
        }

        News news = getExisting(newsId);
        String targetStatus;
        if (News.STATUS_PUBLISHED.equals(news.getStatus())) {
            // 已发布 -> 已撤下，publishTime 与历史数据保留，不物理删除
            targetStatus = News.STATUS_TAKEN_DOWN;
        } else if (News.STATUS_SCHEDULED.equals(news.getStatus())) {
            // 定时待发布下架等价于取消排期，回到审核通过
            targetStatus = News.STATUS_APPROVED;
        } else {
            throw new BusinessException(409, "仅已发布或定时待发布新闻可下架");
        }

        int rows = newsMapper.offline(newsId, targetStatus, LocalDateTime.now());
        if (rows == 0) {
            throw new BusinessException(409, "稿件状态已变更，请刷新后重试");
        }
        return new NewsStatusVO(newsId, targetStatus);
    }

    @Override
    public NewsListVO list(Long categoryId, String status, String keyword, String sort, int page, int size) {
        if (page < 1) {
            throw new BusinessException(400, "page 必须大于等于 1");
        }
        if (size < 1 || size > 50) {
            throw new BusinessException(400, "size 取值范围为 1–50");
        }
        String orderSort = normalizeSort(sort);
        String statusFilter = normalizeStatus(status);
        String keywordFilter = normalizeKeyword(keyword);

        long offset = (long) (page - 1) * size;
        List<News> rows;
        long total;

        if (statusFilter == null) {
            // 不传 status：保持前台行为，只返回已发布且已到发布时间的新闻
            LocalDateTime now = LocalDateTime.now();
            rows = newsMapper.selectPublishedPage(categoryId, keywordFilter, orderSort, now, offset, size);
            total = newsMapper.countPublished(categoryId, keywordFilter, now);
        } else {
            // 传合法 status：B 端按状态查询，不再强制 PUBLISHED，也不限制 publish_time
            rows = newsMapper.selectByStatusPage(categoryId, keywordFilter, statusFilter, orderSort, offset, size);
            total = newsMapper.countByStatus(categoryId, keywordFilter, statusFilter);
        }

        List<NewsListItemVO> list = new ArrayList<>(rows.size());
        for (News news : rows) {
            list.add(new NewsListItemVO(
                    news.getId(),
                    news.getTitle(),
                    news.getSummary(),
                    news.getCoverUrl(),
                    news.getCategoryId(),
                    news.getAuthor(),
                    format(news.getPublishTime()),
                    news.getStatus(),
                    news.getViewCount() == null ? 0L : news.getViewCount(),
                    news.getCommentCount() == null ? 0L : news.getCommentCount()));
        }
        return new NewsListVO(list, total, page, size);
    }

    @Override
    public NewsDetailVO detail(Long newsId, String authorization, String deviceId, String clientIp) {
        LocalDateTime now = LocalDateTime.now();
        // SQL 内强制 status = 'PUBLISHED' 且 publish_time <= now，查不到或未发布一律 404
        News news = newsMapper.selectPublishedById(newsId, now);
        if (news == null) {
            throw new BusinessException(404, "新闻不存在或未发布");
        }

        // 识别读者：登录用户按账号，游客按设备标识，缺省回退 IP
        LoginUser user = jwtUtil.parseOptionalAuthorization(authorization);
        String readerKey;
        if (user != null) {
            readerKey = "u:" + user.getUserId();
        } else if (deviceId != null && !deviceId.isBlank()) {
            readerKey = "d:" + deviceId.trim();
        } else {
            readerKey = "ip:" + (clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.trim());
        }

        // 按自然日去重：同一读者同一天重复打开同一篇新闻不再累加阅读量
        LocalDate today = LocalDate.now(ZONE);
        String dedupKey = newsId + "|" + readerKey;
        boolean[] shouldCount = {false};
        VIEW_DEDUP.compute(dedupKey, (key, previous) -> {
            if (today.equals(previous)) {
                return previous;
            }
            shouldCount[0] = true;
            return today;
        });
        if (shouldCount[0]) {
            // 原子累加，仅对已发布且已到发布时间的新闻生效
            int updated = newsMapper.incrementViewCount(newsId, now);
            if (updated > 0) {
                long current = news.getViewCount() == null ? 0L : news.getViewCount();
                news.setViewCount(current + 1);
            }
        }
        cleanupViewDedup(today);

        return new NewsDetailVO(
                news.getId(),
                news.getStatus(),
                news.getTitle(),
                news.getSummary(),
                news.getContent(),
                news.getCoverUrl(),
                news.getCategoryId(),
                news.getAuthor(),
                format(news.getPublishTime()),
                format(news.getCreateTime()),
                news.getViewCount() == null ? 0L : news.getViewCount(),
                news.getCommentCount() == null ? 0L : news.getCommentCount());
    }

    @Override
    public NewsMineListVO mine(String status, int page, int size, String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        // 我的投稿仅内容编辑与管理员可用
        if (!"EDITOR".equals(user.getRole()) && !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "仅内容编辑或管理员可查看我的投稿");
        }
        if (page < 1) {
            throw new BusinessException(400, "page 必须大于等于 1");
        }
        if (size < 1 || size > 50) {
            throw new BusinessException(400, "size 取值范围为 1–50");
        }
        String statusFilter = normalizeStatus(status);

        long offset = (long) (page - 1) * size;
        List<NewsMineRow> rows = newsMapper.selectMinePage(user.getUserId(), statusFilter, offset, size);
        long total = newsMapper.countMine(user.getUserId(), statusFilter);

        List<NewsMineVO> list = new ArrayList<>(rows.size());
        for (NewsMineRow row : rows) {
            list.add(new NewsMineVO(
                    row.getNewsId(),
                    row.getTitle(),
                    row.getStatus(),
                    format(row.getSubmitTime()),
                    row.getRejectReason(),
                    format(row.getCreateTime())));
        }
        return new NewsMineListVO(list, total, page, size);
    }

    private News getExisting(Long newsId) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BusinessException(404, "新闻不存在");
        }
        return news;
    }

    /**
     * status 参数校验：空白视为未传；非 7 个合法状态统一 400
     */
    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String value = status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(value)) {
            throw new BusinessException(400,
                    "status 参数不合法，仅支持 DRAFT/PENDING/REJECTED/APPROVED/SCHEDULED/PUBLISHED/TAKEN_DOWN");
        }
        return value;
    }

    private String normalizeSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return SORT_PUBLISH_TIME_DESC;
        }
        String trimmed = sort.trim();
        // hot 作为 viewCount_desc 的别名，兼容前台“按热度”排序
        if ("hot".equals(trimmed)) {
            return SORT_VIEW_COUNT_DESC;
        }
        if (!SORT_PUBLISH_TIME_DESC.equals(trimmed)
                && !SORT_PUBLISH_TIME_ASC.equals(trimmed)
                && !SORT_VIEW_COUNT_DESC.equals(trimmed)) {
            throw new BusinessException(400, "sort 仅支持 publishTime_desc、publishTime_asc 或 viewCount_desc");
        }
        return trimmed;
    }

    /**
     * 关键词校验：空白视为未传；超长返回 400
     */
    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String trimmed = keyword.trim();
        if (trimmed.length() > MAX_KEYWORD_LENGTH) {
            throw new BusinessException(400, "关键词不能超过 50 个字符");
        }
        return trimmed;
    }

    /**
     * 去重缓存过大时清理非当天的历史记录，控制内存占用
     */
    private void cleanupViewDedup(LocalDate today) {
        if (VIEW_DEDUP.size() > VIEW_DEDUP_CLEAN_THRESHOLD) {
            VIEW_DEDUP.entrySet().removeIf(entry -> !today.equals(entry.getValue()));
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).format(ISO_OFFSET);
    }
}
