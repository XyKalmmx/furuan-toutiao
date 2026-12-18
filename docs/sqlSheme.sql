-- ============================================================================
-- 福软头条 · 运行时数据库建表脚本
-- 版本：V2.0（与当前实际运行库 furuantoutiao、后端 com.furuan.toutiao 代码一致）
-- 适用：MySQL 8.x
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci
--
-- 说明（重要）：
--   1. 本脚本是“代码实际使用”的 6 张表，表名不带 t_ 前缀：
--        user、category、news、comment、favorite、audit_record
--      后端 SQL 直接使用这些表名，照本脚本建库后代码可直接启动。
--   2. 已包含真实阅读量 news.view_count 与“我的投稿”所需的 news.submitter_id。
--   3. AC-A-03 定时发布未实现：本脚本没有 scheduled_time 字段，业务不会产生 SCHEDULED 状态。
--   4. 早期设计稿中的 news_version、block_word、report、notification、site_config 等表
--      并未落地到当前版本，故不在本脚本中；审核留痕使用 audit_record（无数据库触发器）。
--   5. 脚本使用 CREATE TABLE IF NOT EXISTS，不会删除已有表；栏目种子数据使用 INSERT IGNORE。
--   6. 建库后首次使用：启动后端，打开 admin/register.html 初始化管理员；
--      系统已有管理员后，新账号由管理员在“系统管理 → 用户管理”中创建。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `furuantoutiao`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `furuantoutiao`;

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. 用户表：账号、角色与状态
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `username`    VARCHAR(50)     NOT NULL                COMMENT '用户名/登录账号，全局唯一',
  `password`    VARCHAR(100)    NOT NULL                COMMENT '密码（BCrypt 加密，禁止明文）',
  `nickname`    VARCHAR(50)     DEFAULT NULL            COMMENT '昵称，前台展示',
  `role`        VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户，EDITOR-内容编辑，AUDITOR-审核员，ADMIN-管理员',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-正常，DISABLED-停用',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `phone`       VARCHAR(20)     DEFAULT NULL            COMMENT '手机号（预留，接口只返回脱敏值）',
  `email`       VARCHAR(100)    DEFAULT NULL            COMMENT '邮箱（预留，接口只返回脱敏值）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表：账号、角色与状态';

-- ----------------------------------------------------------------------------
-- 2. 栏目表：新闻分类与导航
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `category` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `name`        VARCHAR(50)     NOT NULL                COMMENT '栏目名称',
  `sort_no`     INT             NOT NULL DEFAULT 0      COMMENT '排序值，数字越小越靠前',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED-显示，DISABLED-隐藏',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='栏目表：新闻分类与导航';

-- ----------------------------------------------------------------------------
-- 3. 新闻表：稿件内容与发布状态
--    submitter_id 用于“我的投稿”按登录用户过滤；view_count 为真实阅读量
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `news` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `title`        VARCHAR(100)    NOT NULL                COMMENT '新闻标题',
  `summary`      VARCHAR(255)    DEFAULT NULL            COMMENT '新闻摘要',
  `content`      LONGTEXT                                COMMENT '新闻正文',
  `cover_url`    VARCHAR(500)    DEFAULT NULL            COMMENT '封面图片地址',
  `category_id`  BIGINT UNSIGNED DEFAULT NULL            COMMENT '所属栏目ID，关联 category.id',
  `author`       VARCHAR(50)     DEFAULT NULL            COMMENT '作者',
  `submitter_id` BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '提交人ID，关联 user.id；“我的投稿”按该字段过滤',
  `status`       VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT-草稿，PENDING-待审核，APPROVED-已通过，PUBLISHED-已发布，REJECTED-已驳回，TAKEN_DOWN-已撤下（SCHEDULED 预留，定时发布未实现）',
  `publish_time` DATETIME        DEFAULT NULL            COMMENT '发布时间，未发布为空',
  `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `view_count`   BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '真实阅读量，详情接口对已发布新闻原子累加',
  PRIMARY KEY (`id`),
  KEY `idx_news_status` (`status`),
  KEY `idx_news_category` (`category_id`),
  KEY `idx_news_submitter` (`submitter_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='新闻表：稿件内容与发布状态';

-- ----------------------------------------------------------------------------
-- 4. 评论表：新闻评论与一级回复
--    status 只有 NORMAL / DELETED，后台“删除”与“屏蔽”均为逻辑删除
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comment` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `news_id`     BIGINT UNSIGNED NOT NULL                COMMENT '新闻ID，关联 news.id',
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '评论人ID，关联 user.id',
  `content`     VARCHAR(500)    NOT NULL                COMMENT '评论内容',
  `parent_id`   BIGINT UNSIGNED NOT NULL DEFAULT 0     COMMENT '父评论ID，0 表示一级评论',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL-正常，DELETED-已删除/已屏蔽',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_comment_news` (`news_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表：新闻评论与一级回复';

-- ----------------------------------------------------------------------------
-- 5. 收藏表：用户收藏的新闻
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '用户ID，关联 user.id',
  `news_id`     BIGINT UNSIGNED NOT NULL                COMMENT '新闻ID，关联 news.id',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE-已收藏，CANCELED-已取消',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite_user_news` (`user_id`, `news_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表：用户收藏的新闻';

-- ----------------------------------------------------------------------------
-- 6. 审核记录表：新闻审核留痕（当前版本由审核接口 INSERT，只增不改）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `audit_record` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID，自增唯一',
  `news_id`     BIGINT UNSIGNED NOT NULL                COMMENT '新闻ID，关联 news.id',
  `auditor_id`  BIGINT UNSIGNED NOT NULL                COMMENT '审核人ID，关联 user.id',
  `result`      VARCHAR(20)     NOT NULL                COMMENT '审核结果：APPROVED-通过，REJECTED-驳回',
  `opinion`     VARCHAR(500)    DEFAULT NULL            COMMENT '审核意见（驳回时不少于 10 字）',
  `status`      VARCHAR(20)     NOT NULL DEFAULT 'VALID' COMMENT '状态：VALID-有效',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_news` (`news_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审核记录表：新闻审核留痕';

-- ----------------------------------------------------------------------------
-- 初始化数据：栏目（与当前运行库一致）
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO `category` (`id`, `name`, `sort_no`, `status`) VALUES
  (1, '校园动态', 1, 'ENABLED'),
  (2, '通知公告', 2, 'ENABLED'),
  (3, '教学科研', 3, 'ENABLED'),
  (4, '学生活动', 4, 'ENABLED'),
  (5, '招生就业', 5, 'ENABLED');
