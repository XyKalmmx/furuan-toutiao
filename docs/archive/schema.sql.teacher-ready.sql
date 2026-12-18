-- ============================================================================
-- 福软头条 · 数据库建表语句（老师要求版）
-- 用法：双击打开 furuantoutiao 数据库 → 查询 → 新建查询 → 全部粘贴 → 运行
-- 库名：furuantoutiao  字符集：utf8mb4
-- 6 张表：user / news / comment / category / favorite / audit_record
-- 每张表：主键 id、status 状态字段、中文注释、create_time/update_time
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `furuantoutiao`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `furuantoutiao`;
SET NAMES utf8mb4;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `user` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `username`    VARCHAR(50)     NOT NULL COMMENT '用户名/登录账号',
  `password`    VARCHAR(100)    NOT NULL COMMENT '密码（BCrypt 加密）',
  `nickname`    VARCHAR(50)     DEFAULT NULL COMMENT '昵称，前台展示',
  `phone`       VARCHAR(20)     DEFAULT NULL COMMENT '手机号（预留，列表脱敏展示）',
  `email`       VARCHAR(100)    DEFAULT NULL COMMENT '邮箱（预留，列表脱敏展示）',
  `role`        VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户，EDITOR-编辑，AUDITOR-审核员，ADMIN-管理员',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-正常，DISABLED-停用',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表：账号、角色与状态';

-- 2. 栏目表
CREATE TABLE IF NOT EXISTS `category` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `name`        VARCHAR(50)     NOT NULL COMMENT '栏目名称',
  `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '排序值，数字越小越靠前',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-显示，DISABLED-隐藏',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='栏目表：新闻分类与导航';

-- 3. 新闻表
CREATE TABLE IF NOT EXISTS `news` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `title`       VARCHAR(100)    NOT NULL COMMENT '新闻标题',
  `summary`     VARCHAR(255)    DEFAULT NULL COMMENT '新闻摘要',
  `content`     LONGTEXT        COMMENT '新闻正文',
  `cover_url`   VARCHAR(500)    DEFAULT NULL COMMENT '封面图片地址',
  `category_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '所属栏目ID，关联 category.id',
  `author`      VARCHAR(50)     DEFAULT NULL COMMENT '作者',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT-草稿，PENDING-待审核，APPROVED-已通过，PUBLISHED-已发布，REJECTED-已驳回',
  `publish_time` DATETIME       DEFAULT NULL COMMENT '发布时间',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_news_status` (`status`),
  KEY `idx_news_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='新闻表：稿件内容与发布状态';

-- 4. 评论表
CREATE TABLE IF NOT EXISTS `comment` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `news_id`     BIGINT UNSIGNED NOT NULL COMMENT '新闻ID，关联 news.id',
  `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '评论人ID，关联 user.id',
  `content`     VARCHAR(500)    NOT NULL COMMENT '评论内容',
  `parent_id`   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父评论ID，0表示一级评论',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL-正常，DELETED-已删除',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_comment_news` (`news_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表：新闻评论与一级回复';

-- 5. 收藏表
CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID，关联 user.id',
  `news_id`     BIGINT UNSIGNED NOT NULL COMMENT '新闻ID，关联 news.id',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE-已收藏，CANCELED-已取消',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite_user_news` (`user_id`, `news_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表：用户收藏的新闻';

-- 6. 审核记录表
CREATE TABLE IF NOT EXISTS `audit_record` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `news_id`     BIGINT UNSIGNED NOT NULL COMMENT '新闻ID，关联 news.id',
  `auditor_id`  BIGINT UNSIGNED NOT NULL COMMENT '审核人ID，关联 user.id',
  `result`      VARCHAR(20)     NOT NULL COMMENT '审核结果：APPROVED-通过，REJECTED-驳回',
  `opinion`     VARCHAR(500)    DEFAULT NULL COMMENT '审核意见',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'VALID' COMMENT '状态：VALID-有效',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_news` (`news_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审核记录表：新闻审核留痕';
