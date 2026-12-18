-- ============================================================================
-- 福软头条 · 老师要求的 6 张表（user/news/comment/category/favorite/audit_record）
-- 在现有库 furuan_toutiao 下新建，与原有 10 张 t_ 表共存
-- 每张表均含：BIGINT UNSIGNED 自增主键、status 状态字段、全中文 COMMENT
-- ============================================================================
USE `furuan_toutiao`;
SET NAMES utf8mb4;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `user` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `account`       VARCHAR(50)     NOT NULL                COMMENT '登录账号（学号/工号/手机号），全局唯一',
  `password_hash` VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 加密后的密码，禁止明文保存',
  `nickname`      VARCHAR(50)     NOT NULL                COMMENT '昵称，用于评论区与前台展示',
  `avatar_url`    VARCHAR(500)    DEFAULT NULL            COMMENT '头像地址',
  `phone`         VARCHAR(20)     DEFAULT NULL            COMMENT '手机号（脱敏展示）',
  `email`         VARCHAR(100)    DEFAULT NULL            COMMENT '邮箱（脱敏展示）',
  `role`          VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户，EDITOR-内容编辑，AUDITOR-审核员，ADMIN-管理员',
  `status`        VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '账号状态：ENABLED-正常，DISABLED-停用，CANCELED-已注销',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_account` (`account`),
  CONSTRAINT `chk_user_role` CHECK (`role` IN ('USER','EDITOR','AUDITOR','ADMIN')),
  CONSTRAINT `chk_user_status` CHECK (`status` IN ('ENABLED','DISABLED','CANCELED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表：账号、角色与账号状态';

-- 2. 栏目表
CREATE TABLE IF NOT EXISTS `category` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `code`        VARCHAR(30)     NOT NULL                COMMENT '栏目编码，用于 URL 参数，全局唯一',
  `name`        VARCHAR(50)     NOT NULL                COMMENT '栏目名称，展示在前台导航',
  `intro`       VARCHAR(255)    DEFAULT NULL            COMMENT '栏目简介，展示在栏目页头部',
  `sort_no`     INT             NOT NULL DEFAULT 0      COMMENT '排序值，数字越小越靠前',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '栏目状态：ENABLED-显示，DISABLED-隐藏',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_code` (`code`),
  KEY `idx_category_sort` (`status`, `sort_no`),
  CONSTRAINT `chk_category_status` CHECK (`status` IN ('ENABLED','DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='栏目表：前台导航与新闻归类';

-- 3. 新闻主表
CREATE TABLE IF NOT EXISTS `news` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `title`          VARCHAR(100)    NOT NULL                COMMENT '新闻标题，不超过 100 字',
  `summary`        VARCHAR(255)    DEFAULT NULL            COMMENT '新闻摘要，列表两行截断展示',
  `content`        LONGTEXT        NOT NULL                COMMENT '新闻正文，保存富文本 HTML',
  `cover_url`      VARCHAR(500)    DEFAULT NULL            COMMENT '封面图片地址',
  `category_id`    BIGINT UNSIGNED NOT NULL                COMMENT '所属栏目ID，关联 category.id',
  `submitter_id`   BIGINT UNSIGNED NOT NULL                COMMENT '提交人ID，关联 user.id',
  `author`         VARCHAR(50)     DEFAULT NULL            COMMENT '作者，如“校记者团 林晓”',
  `source`         VARCHAR(100)    DEFAULT NULL            COMMENT '来源，如“党委宣传部”',
  `status`         VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT '新闻状态：DRAFT-草稿，PENDING-待审核，REJECTED-已驳回，APPROVED-审核通过，PUBLISHED-已发布，TAKEN_DOWN-已撤下',
  `view_count`     INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '浏览次数，同一读者同一天只累计一次',
  `publish_time`   DATETIME        DEFAULT NULL            COMMENT '实际发布时间，前台按该时间倒序',
  `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_news_category_status` (`category_id`, `status`),
  KEY `idx_news_status_publish` (`status`, `publish_time`),
  CONSTRAINT `chk_news_status` CHECK (`status` IN ('DRAFT','PENDING','REJECTED','APPROVED','PUBLISHED','TAKEN_DOWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='新闻主表：稿件内容与审核发布状态';

-- 4. 评论表
CREATE TABLE IF NOT EXISTS `comment` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `news_id`     BIGINT UNSIGNED NOT NULL                COMMENT '所属新闻ID，关联 news.id',
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '评论人ID，关联 user.id',
  `parent_id`   BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '父评论ID，0 表示一级评论，仅支持一级回复',
  `content`     VARCHAR(500)    NOT NULL                COMMENT '评论内容，不超过 500 字',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'NORMAL' COMMENT '评论状态：NORMAL-正常，DELETED-已删除（前台立即隐藏）',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间，即评论发表时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_comment_news_status` (`news_id`, `status`, `create_time`),
  KEY `idx_comment_user` (`user_id`, `create_time`),
  KEY `idx_comment_parent` (`parent_id`),
  CONSTRAINT `chk_comment_status` CHECK (`status` IN ('NORMAL','DELETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表：新闻评论与一级回复';

-- 5. 收藏表
CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '收藏人ID，关联 user.id',
  `news_id`     BIGINT UNSIGNED NOT NULL                COMMENT '被收藏新闻ID，关联 news.id',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'NORMAL' COMMENT '收藏状态：NORMAL-已收藏，CANCELED-已取消收藏',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite_user_news` (`user_id`, `news_id`),
  KEY `idx_favorite_user` (`user_id`, `status`),
  CONSTRAINT `chk_favorite_status` CHECK (`status` IN ('NORMAL','CANCELED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表：用户收藏新闻的记录';

-- 6. 审核记录表（只增不改）
CREATE TABLE IF NOT EXISTS `audit_record` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `news_id`       BIGINT UNSIGNED NOT NULL                COMMENT '被审核新闻ID，关联 news.id',
  `submitter_id`  BIGINT UNSIGNED NOT NULL                COMMENT '提交人ID，关联 user.id',
  `submit_time`   DATETIME        NOT NULL                COMMENT '本次提交时间',
  `submit_count`  INT UNSIGNED    NOT NULL DEFAULT 1      COMMENT '该新闻的第几次提交，驳回后重提递增',
  `auditor_id`    BIGINT UNSIGNED NOT NULL                COMMENT '审核人ID，关联 user.id',
  `audit_time`    DATETIME        NOT NULL                COMMENT '审核时间',
  `result`        VARCHAR(20)     NOT NULL                COMMENT '审核结果：APPROVED-通过，REJECTED-驳回',
  `opinion`       VARCHAR(500)    DEFAULT NULL            COMMENT '审核意见，驳回时必填并作为驳回原因',
  `status`        VARCHAR(20)     NOT NULL DEFAULT 'VALID' COMMENT '记录状态：VALID-有效，记录只增不改',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_news` (`news_id`, `audit_time`),
  KEY `idx_audit_auditor` (`auditor_id`, `audit_time`),
  CONSTRAINT `chk_audit_result` CHECK (`result` IN ('APPROVED','REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审核记录表：每次提交与审核结果的只读留痕';

-- 完成：共 6 张老师要求的表
