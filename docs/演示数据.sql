-- ============================================================================
-- 福软头条 · 功能演示数据脚本（可重复执行）
-- 适用：MySQL 8，库 furuantoutiao
-- 说明：
--   1. 本脚本用于“功能演示”前重置环境，也用于演示结束后清理演示过程数据并恢复种子。
--      整份脚本幂等：执行前后均得到同一套演示种子状态。
--   2. 演示种子数据统一使用标题前缀 `演示-`、评论前缀 `演示-评论：`，
--      清理时只删除这些演示数据，不影响库内其它业务/演示账号数据。
--   3. 演示过程中新增的稿件请以 `演示-` 作为标题前缀、新增评论以 `演示-评论：` 开头，
--      演示结束后再次执行本脚本即可将它们清理并恢复种子。
--   4. 种子覆盖：5 个栏目各至少 1 条 PUBLISHED；另有 PENDING 2 条、DRAFT 1 条、
--      REJECTED 1 条、APPROVED 1 条；评论 4 条、收藏 3 条。
--   5. 固定主键区段：news 9001~9011、audit_record 9001、comment 9001~9004、
--      favorite 9001~9003，便于演示脚本与数据库核对 SQL 引用。
-- ============================================================================

USE `furuantoutiao`;
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 一、清理旧演示数据（只清理 `演示-` 前缀及其关联记录）
-- ----------------------------------------------------------------------------
DELETE FROM `favorite`
WHERE `news_id` IN (SELECT `id` FROM `news` WHERE `title` LIKE '演示-%');

DELETE FROM `comment`
WHERE `news_id` IN (SELECT `id` FROM `news` WHERE `title` LIKE '演示-%')
   OR `content` LIKE '演示-%';

DELETE FROM `audit_record`
WHERE `news_id` IN (SELECT `id` FROM `news` WHERE `title` LIKE '演示-%');

DELETE FROM `news` WHERE `title` LIKE '演示-%';

-- 清理演示评论与演示收藏的残留（防止种子外演示动作遗留）
DELETE FROM `comment` WHERE `content` LIKE '演示-%';
DELETE FROM `favorite`
WHERE `user_id` = (SELECT `id` FROM `user` WHERE `username` = 'demouser01')
  AND `news_id` BETWEEN 9001 AND 9099;

-- ----------------------------------------------------------------------------
-- 二、演示种子：新闻（9001~9011）
--    submitter_id=16（editor01）用于“我的投稿”；审核人为 17（auditor01）
-- ----------------------------------------------------------------------------
INSERT INTO `news`
  (`id`, `title`, `summary`, `content`, `cover_url`, `category_id`, `author`, `submitter_id`,
   `status`, `publish_time`, `create_time`, `update_time`, `view_count`)
VALUES
  (9001, '演示-校园动态：我校举办冬季校园文化节',
   '12 月校园文化节在中心广场开幕，师生共同参与社团展演与创意市集。',
   '<p>12 月 16 日上午，我校冬季校园文化节在中心广场开幕。本次文化节设置社团展演、创意市集与非遗体验三个板块，吸引众多师生参与。</p><p>活动现场秩序良好，各项活动将持续至本周五。</p>',
   NULL, 1, '演示记者 张宁', 16, 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), 12),

  (9002, '演示-通知公告：2026年寒假放假安排通知',
   '根据校历安排，2026 年寒假自 1 月 12 日起放假，请各单位做好值班安排。',
   '<p>各部门、各学院：根据学校校历安排，2026 年寒假放假时间为 1 月 12 日至 2 月 28 日，3 月 1 日学生返校报到。</p><p>请各单位妥善做好假期值班与安全工作。</p>',
   NULL, 2, '教务处', 16, 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 8),

  (9003, '演示-教学科研：青年教师教学能力提升培训举行',
   '教务处组织青年教师开展教学能力提升专题培训，共有 60 余名教师参加。',
   '<p>近日，教务处在实训楼报告厅举办青年教师教学能力提升培训，围绕课程设计、课堂互动与教学评价展开研讨。</p>',
   NULL, 3, '教务处', 16, 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 20 HOUR), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR), 5),

  (9004, '演示-学生活动：志愿服务月启动仪式顺利举行',
   '志愿服务月在学生活动中心启动，各学院志愿者代表参加授旗仪式。',
   '<p>12 月 15 日，我校志愿服务月启动仪式在学生活动中心举行。志愿者代表宣读倡议书，并开展首场校园环境维护志愿服务。</p>',
   NULL, 4, '校团委', 16, 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 10 HOUR), DATE_SUB(NOW(), INTERVAL 12 HOUR), DATE_SUB(NOW(), INTERVAL 10 HOUR), 3),

  (9005, '演示-招生就业：学院举办2027届毕业生双选会',
   '双选会邀请 80 余家企业进校招聘，提供岗位 1200 余个。',
   '<p>12 月 17 日，学院 2027 届毕业生校园双选会在体育馆举行，参会企业涵盖软件、智能制造与现代服务等行业。</p>',
   NULL, 5, '招生就业处', 16, 'PUBLISHED', DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR), 6),

  (9006, '演示-待审稿件：学院开展实验室安全专项检查',
   '实验实训中心联合保卫处开展实验室安全专项检查，排查用电与消防隐患。',
   '<p>为做好期末实验实训安全保障，实验实训中心联合保卫处对全校实验室开展专项检查，重点排查用电线路、消防器材与危化品管理。</p>',
   NULL, 1, '内容编辑', 16, 'PENDING', NULL, DATE_SUB(NOW(), INTERVAL 4 HOUR), DATE_SUB(NOW(), INTERVAL 4 HOUR), 0),

  (9007, '演示-待审稿件：图书馆延长开放时间通知',
   '期末复习期间图书馆阅览区延长开放至 22:30。',
   '<p>为满足期末复习需求，图书馆自本周起将阅览区开放时间延长至 22:30，请读者合理安排时间。</p>',
   NULL, 2, '内容编辑', 16, 'PENDING', NULL, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), 0),

  (9008, '演示-草稿：校企合作签约仪式筹备中',
   '学院与两家合作企业拟于下周举行校企合作签约仪式。',
   '<p>校企合作签约仪式筹备工作正在推进，相关议程与参会名单待最终确认。</p>',
   NULL, 3, '内容编辑', 16, 'DRAFT', NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR), 0),

  (9009, '演示-已驳回：学生社团招新活动报道',
   '社团招新活动在校道举行，各社团设置展位进行展示。',
   '<p>本周社团招新活动在校道举行，各社团通过展位展示特色活动。</p>',
   NULL, 4, '内容编辑', 16, 'REJECTED', NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 5 HOUR), 0),

  (9010, '演示-已通过待发布：校园招聘实习岗位信息汇总',
   '招生就业处汇总近期实习岗位信息，供在校学生查询。',
   '<p>招生就业处汇总了近期合作企业提供的实习岗位信息，包含岗位要求与投递方式，请同学们按需查看。</p>',
   NULL, 5, '内容编辑', 16, 'APPROVED', NULL, DATE_SUB(NOW(), INTERVAL 6 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR), 0),

  (9011, '演示-待审稿件：校园网络服务升级维护公告',
   '网络信息中心计划于周日凌晨开展校园网络服务升级维护。',
   '<p>网络信息中心计划于本周日凌晨 0:00 至 4:00 开展校园网络服务升级维护，期间部分网络服务可能短暂中断。</p>',
   NULL, 2, '内容编辑', 16, 'PENDING', NULL, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR), 0);

-- ----------------------------------------------------------------------------
-- 三、演示种子：审核记录（9001 关联已驳回稿件 9009）
-- ----------------------------------------------------------------------------
INSERT INTO `audit_record`
  (`id`, `news_id`, `auditor_id`, `result`, `opinion`, `status`, `create_time`, `update_time`)
VALUES
  (9001, 9009, 17, 'REJECTED', '演示驳回：缺少活动举办时间与地点信息，请补充后重新提交。', 'VALID', DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 5 HOUR));

-- ----------------------------------------------------------------------------
-- 四、演示种子：评论（9001~9004）
--    关联公开稿件 9001、9002、9005 与用户 demouser01（id=13）
-- ----------------------------------------------------------------------------
INSERT INTO `comment`
  (`id`, `news_id`, `user_id`, `content`, `parent_id`, `status`, `create_time`, `update_time`)
VALUES
  (9001, 9001, 13, '演示-评论：文化节活动很丰富，期待周五的社团展演。', 0, 'NORMAL', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (9002, 9001, 13, '演示-评论：创意市集的手作摊位很有特色。', 0, 'NORMAL', DATE_SUB(NOW(), INTERVAL 20 HOUR), DATE_SUB(NOW(), INTERVAL 20 HOUR)),
  (9003, 9002, 13, '演示-评论：放假时间安排很清晰，已转发给同学。', 0, 'NORMAL', DATE_SUB(NOW(), INTERVAL 12 HOUR), DATE_SUB(NOW(), INTERVAL 12 HOUR)),
  (9004, 9005, 13, '演示-评论：双选会企业质量不错，准备投递简历。', 0, 'NORMAL', DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR));

-- ----------------------------------------------------------------------------
-- 五、演示种子：收藏（9001~9003，demouser01 已收藏 9001/9002/9003）
-- ----------------------------------------------------------------------------
INSERT INTO `favorite`
  (`id`, `user_id`, `news_id`, `status`, `create_time`, `update_time`)
VALUES
  (9001, 13, 9001, 'ACTIVE', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (9002, 13, 9002, 'ACTIVE', DATE_SUB(NOW(), INTERVAL 18 HOUR), DATE_SUB(NOW(), INTERVAL 18 HOUR)),
  (9003, 13, 9003, 'ACTIVE', DATE_SUB(NOW(), INTERVAL 10 HOUR), DATE_SUB(NOW(), INTERVAL 10 HOUR));

-- ----------------------------------------------------------------------------
-- 六、演示前核对 SQL（只读，执行脚本后可单独运行查看）
-- ----------------------------------------------------------------------------
-- SELECT `id`, `category_id`, `status`, `submitter_id`, `title` FROM `news`
--  WHERE `title` LIKE '演示-%' ORDER BY `id`;
-- SELECT `category_id`, `status`, COUNT(*) AS cnt FROM `news`
--  WHERE `title` LIKE '演示-%' GROUP BY `category_id`, `status` ORDER BY `category_id`, `status`;
