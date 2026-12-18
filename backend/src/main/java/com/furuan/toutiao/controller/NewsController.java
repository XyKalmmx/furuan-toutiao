package com.furuan.toutiao.controller;

import com.furuan.toutiao.common.Result;
import com.furuan.toutiao.dto.NewsAddRequest;
import com.furuan.toutiao.dto.NewsAuditRequest;
import com.furuan.toutiao.dto.NewsPublishRequest;
import com.furuan.toutiao.entity.News;
import com.furuan.toutiao.service.NewsService;
import com.furuan.toutiao.vo.NewsAddVO;
import com.furuan.toutiao.vo.NewsAuditVO;
import com.furuan.toutiao.vo.NewsDetailVO;
import com.furuan.toutiao.vo.NewsListVO;
import com.furuan.toutiao.vo.NewsMineListVO;
import com.furuan.toutiao.vo.NewsPublishVO;
import com.furuan.toutiao.vo.NewsStatusVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;

    /**
     * 发布新闻（草稿）
     */
    @PostMapping("/add")
    public Result<NewsAddVO> add(@RequestHeader(value = "Authorization", required = false) String authorization,
                                 @Valid @RequestBody NewsAddRequest request) {
        return Result.ok("草稿创建成功", newsService.add(request, authorization));
    }

    /**
     * 提交审核
     */
    @PostMapping("/submit/{id}")
    public Result<NewsStatusVO> submit(@PathVariable Long id,
                                       @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok("已提交审核", newsService.submit(id, authorization));
    }

    /**
     * 审核新闻
     */
    @PostMapping("/audit/{id}")
    public Result<NewsAuditVO> audit(@PathVariable Long id,
                                     @Valid @RequestBody NewsAuditRequest request,
                                     @RequestHeader(value = "Authorization", required = false) String authorization) {
        NewsAuditVO vo = newsService.audit(id, request, authorization);
        // 驳回与通过都是成功响应，仅提示语不同
        String message = News.STATUS_REJECTED.equals(vo.getStatus()) ? "已驳回" : "审核通过，等待管理员发布";
        return Result.ok(message, vo);
    }

    /**
     * 发布新闻（管理员，仅审核通过稿件）
     */
    @PostMapping("/{id}/publish")
    public Result<NewsPublishVO> publish(@PathVariable Long id,
                                         @Valid @RequestBody NewsPublishRequest request,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok("发布成功", newsService.publish(id, request, authorization));
    }

    /**
     * 下架新闻
     */
    @PostMapping("/offline/{id}")
    public Result<NewsStatusVO> offline(@PathVariable Long id,
                                        @RequestHeader(value = "Authorization", required = false) String authorization) {
        NewsStatusVO vo = newsService.offline(id, authorization);
        String message = News.STATUS_APPROVED.equals(vo.getStatus()) ? "已取消定时发布排期" : "已下架";
        return Result.ok(message, vo);
    }

    /**
     * 新闻列表：不传 status 时保持前台行为（只返回已发布新闻）；
     * 传 status 时按状态查询，供 B 端拉取待审等稿件
     */
    @GetMapping("/list")
    public Result<NewsListVO> list(@RequestParam(required = false) Long categoryId,
                                   @RequestParam(required = false) String status,
                                   @RequestParam(required = false) String keyword,
                                   @RequestParam(required = false) String sort,
                                   @RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size) {
        return Result.ok(newsService.list(categoryId, status, keyword, sort, page, size));
    }

    /**
     * 我的投稿：按当前登录用户查询本人稿件，支持 status 筛选；仅内容编辑与管理员可用
     */
    @GetMapping("/mine")
    public Result<NewsMineListVO> mine(@RequestParam(required = false) String status,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size,
                                       @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok(newsService.mine(status, page, size, authorization));
    }

    /**
     * 新闻详情（前台公开，只返回已发布且已到发布时间的新闻）。
     * 支持可选登录 Token 与设备标识，用于阅读量按自然日去重。
     */
    @GetMapping("/detail/{id}")
    public Result<NewsDetailVO> detail(@PathVariable Long id,
                                       @RequestHeader(value = "Authorization", required = false) String authorization,
                                       @RequestHeader(value = "X-Device-Id", required = false) String deviceId,
                                       HttpServletRequest request) {
        return Result.ok(newsService.detail(id, authorization, deviceId, resolveClientIp(request)));
    }

    /**
     * 获取客户端 IP：优先取代理头 X-Forwarded-For 的第一段，其次取 RemoteAddr
     */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > -1 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }

    /**
     * 路径参数或查询参数类型错误（如 id 非数字）统一返回 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Result.error(400, "参数格式不正确"));
    }
}
