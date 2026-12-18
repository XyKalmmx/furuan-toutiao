package com.furuan.toutiao.service;

import com.furuan.toutiao.dto.NewsAddRequest;
import com.furuan.toutiao.dto.NewsAuditRequest;
import com.furuan.toutiao.dto.NewsPublishRequest;
import com.furuan.toutiao.vo.NewsAddVO;
import com.furuan.toutiao.vo.NewsAuditVO;
import com.furuan.toutiao.vo.NewsDetailVO;
import com.furuan.toutiao.vo.NewsListVO;
import com.furuan.toutiao.vo.NewsMineListVO;
import com.furuan.toutiao.vo.NewsPublishVO;
import com.furuan.toutiao.vo.NewsStatusVO;

public interface NewsService {

    /**
     * 发布新闻（草稿）
     *
     * @param authorization 请求头 Authorization，Bearer 格式
     */
    NewsAddVO add(NewsAddRequest request, String authorization);

    /**
     * 提交审核：DRAFT / REJECTED -> PENDING
     */
    NewsStatusVO submit(Long newsId, String authorization);

    /**
     * 审核：PENDING -> APPROVED / REJECTED
     */
    NewsAuditVO audit(Long newsId, NewsAuditRequest request, String authorization);

    /**
     * 发布：APPROVED -> PUBLISHED，写入 publish_time
     */
    NewsPublishVO publish(Long newsId, NewsPublishRequest request, String authorization);

    /**
     * 下架：PUBLISHED -> TAKEN_DOWN；SCHEDULED 取消排期回到 APPROVED
     */
    NewsStatusVO offline(Long newsId, String authorization);

    /**
     * 新闻列表：不传 status 时保持前台可见性规则（只返回已发布且已到发布时间）；
     * 传合法 status 时按状态查询，供 B 端拉取待审等稿件。
     *
     * @param keyword 关键词，匹配标题、摘要、正文；空白视为未传
     */
    NewsListVO list(Long categoryId, String status, String keyword, String sort, int page, int size);

    /**
     * 前台新闻详情，只返回已发布且已到发布时间的新闻；
     * 阅读量按读者标识（登录账号 / 设备标识 / IP）按自然日去重累加
     */
    NewsDetailVO detail(Long newsId, String authorization, String deviceId, String clientIp);

    /**
     * 我的投稿：按当前登录用户查询本人稿件，支持状态筛选；仅 EDITOR / ADMIN 可用
     */
    NewsMineListVO mine(String status, int page, int size, String authorization);
}
