# 福软头条 · 最终交付（演示 + 核对 + 打包）Prompt

> 用法：把下方「提示词正文」整段复制给 AI；命名占位符已替换为 `2606730183-陈胤华`。
> 上下文不足时，可先发「通用背景 + 硬约束 + 步骤 1」，完成后依次补发步骤 2、步骤 3。
> 本文件是提示词底稿，不属于交付清单，不打包进最终 zip。

---

## 提示词正文

### 角色与目标

你是「福软头条」全栈项目的交付工程师。项目开发与系统测试已结束，现在完成课程最终任务：**功能演示 → 文档与代码清单核对 → 打包归档提交**。只做交付相关动作，不新增业务功能、不改业务逻辑。

### 项目事实（以此为准，不要重新猜测）

- 工作区：`E:\作业\作业2`（Windows，命令用 Git Bash 或 PowerShell，路径带中文要加引号）。
- 后端：Spring Boot 3.3.5 + MyBatis-Plus + MySQL 8，包根 `com.furuan.toutiao`，端口 8080；库 `furuantoutiao`，仅 6 张表：`user`、`category`、`news`、`comment`、`favorite`、`audit_record`（无 `t_` 前缀）。
- 鉴权：JWT HS256 无状态，2 小时；Token 存 localStorage `ft_token` / `ft_user`；成功响应 `code=0`。
- 新闻状态全大写：`DRAFT / PENDING / REJECTED / APPROVED / SCHEDULED / PUBLISHED / TAKEN_DOWN`；审核通过 ≠ 发布，发布走独立 `POST /api/news/{id}/publish`；驳回为 `REJECTED`。
- 明确不做：AC-A-03 定时发布（无 `scheduled_time`、无 `@Scheduled`）、AC-C-04 验证码；注册入口已关闭（仅系统无 ADMIN 时本机可注册，已有 ADMIN 返回 403），管理员通过后台建号。**不得把这些 ⛔ 改成 ✅。**
- 构建环境：JDK 17 固定 `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot`（JDK 24 会 Lombok 报错）；Maven 在 `E:\作业\作业2\tools\apache-maven-3.9.9`；MySQL 数据目录 `C:\Users\FWYXZ\mysql-test-data`（非 Windows 服务，需 `mysqld.exe --datadir=... --port=3306` 启动）。脚本：`MySQL启动服务.bat`、`编译启动后端.bat`（CRLF）。
- 现有构建：`backend/target/furuantoutiao-1.0.0-SNAPSHOT.jar`（2026-12-18 19:19）。
- 前端现状：C 端 4 个页面（`index.html`、`detail.html`、`login.html`、`profile.html`）+ `style.css` + `js/` 目前在**项目根目录**；B 端在 `admin/`（`admin/js`、`admin/css` 独立），其中 7 处 `href="../index.html"` 用于“返回前台”。页面通过 5500 静态服务访问，Spring Boot 不托管静态页。
- 文档现状：根目录有 `SRS.md`（V2.3）、`技术方案设计.md`；`docs/` 有 `前端详细设计.md`、`用户接口设计.md`、`新闻接口设计.md`、`互动与治理接口设计.md`、`schema.sql`、`系统测试用例.md`（103 条）、`系统测试报告.md`；**缺少 `docs/系统测试用例_定稿.md`**；另有过程文件（`审阅与补强清单-20261202.md`、`schema.sql.bak`、`teacher-schema.sql`、旧模块测试文档等）。
- 测试结论（以 `docs/系统测试报告.md` 为准）：103 条，通过 101、失败 1（TC-A-16-01，用例设计问题：账号模糊匹配首项为 sysuser2）、阻塞 1（TC-C-03-02 未等满 15 分钟解锁），Bug 0 条，34 条 GWT 覆盖 100%。
- 账号：`admin/Admin123456`（ADMIN）、`demo_admin/Admin1234`（ADMIN）、`editor01/Editor123456`（EDITOR）、`auditor01/Auditor123456`（AUDITOR）、`demouser01/Demo1234`（USER）。
- 已有截图 62 张在 `screenshots/`（含 C 端 8 张、B 端 19 张、系统测试 3 张、代码/页面展示 html 等）。

### 硬约束（必须遵守）

1. 不改业务代码、接口、表结构、SRS 验收口径；只允许：`client/` 目录迁移与链接修复、文档补充/修正、演示数据脚本、核对清单、交付说明、打包。
2. 不伪造结果：没跑通就写 FAIL 和原因；报告、定稿、用例三处数字必须一致；不得把 ⛔/⚠️ 写成 ✅。
3. 已有截图与文档内容保留；新增截图命名 `screenshots/交付NN-说明.png`；`.miora`、`.html` 展示源文件不进最终 zip。
4. 不删除 `.workbuddy`；移动/改名文件前先确认无其它引用；数据库操作只动演示/测试数据，不整库清空。
5. 文档 UTF-8；bat 保持 CRLF；交付说明里不写本机临时路径（如 Temp 下的 static-server.js）。

---

### 步骤 1：功能演示（准备 + 走通 + 记录）

1. **环境自检**：确认 3306、8080（`GET http://127.0.0.1:8080/api/news/list` 返回 `code=0`）、5500 可用；不可用则用现有 bat 或等价命令启动。数据库账号密码从 `backend/src/main/resources/application.yml` 读取。
2. **演示数据**：先查询现有数据；编写可重复执行的 `docs/演示数据.sql`（演示前重置 + 演示后清理），确保：每个分类至少 1 条 `PUBLISHED`、至少 1 条 `PENDING`、1 条 `DRAFT`、1 条 `REJECTED`，且已有评论/收藏各若干。执行并记录关键 ID。
3. **编写 `docs/功能演示脚本.md`**，覆盖 7 项：
   - C 端：① 浏览新闻（列表/分类筛选/详情）② 登录（先错密码看提示，再正确登录）③ 评论（提交成功 + 我的评论可见）④ 收藏（切换后按钮变色，再点取消）
   - B 端：⑤ 发布新闻（editor01 提交审核）⑥ 审核通过/驳回（auditor01 通过 1 条 → C 端可见；驳回 1 条 → 状态 REJECTED 且 C 端不可见）⑦ 看板统计（六项统计与数据库核对）
   - 每项包含：演示编号、入口 URL、账号、前置条件、操作步骤、预期页面现象、涉及接口（方法/路径/关键字段）、数据库核对 SQL 与预期值、可选异常补充。
   - 推荐演示顺序（数据流闭环）：B 端发布 → B 端审核通过/驳回 → C 端浏览/登录/评论/收藏 → B 端看板（数字随前面操作变化）。
   - 附：分镜表（时长/口播要点）便于录屏；注明 C 端迁移后入口为 `http://127.0.0.1:5500/client/index.html`。
4. **实际走通**：用 curl 或页面逐项执行，核对“接口返回 = 数据库 = 页面现象”；不一致先判断是演示数据/环境问题还是代码问题——数据/环境可修则修，代码问题只记录不擅改。
5. **截图**：优先引用 `screenshots/` 已有截图（在脚本中按文件名标注）；7 项中缺少关键画面的补截（发布成功、审核通过后 C 端可见、驳回后不可见、看板统计、C 端列表/登录/评论/收藏），存 `screenshots/交付NN-*.png`。
6. **产出 `docs/功能演示记录.md`**：实际执行时间、7 项 PASS/FAIL、每项关键接口响应片段与数据库核对值、截图文件名、遗留问题。演示结束执行清理 SQL，保留演示种子数据并在文档中注明。

### 步骤 2：文档与代码清单核对

1. **目录规范化**：
   - 新建 `client/`：将根目录 `index.html`、`detail.html`、`login.html`、`profile.html`、`style.css`、`js/` 迁入；将 `admin/` 下 7 处 `../index.html` 改为 `../client/index.html`；全量检查 `client/` 与 `admin/` 的引用；启动 5500 静态服务冒烟 C 端 4 页 + B 端 7 页，无 404、无控制台报错；更新文档/演示脚本中的 C 端入口路径。
   - 文档归位：`SRS.md`、`技术方案设计.md` 移入 `docs/`；修复移动后失效的 Markdown 链接（如技术方案设计里的 `docs/schema.sql` → `schema.sql`）；反引号中的“相对项目根”路径说明可保留。
   - `docs/` 只保留清单 9 份 + `schema.sql` + 本阶段新增文档；`schema.sql.bak`、`teacher-schema.sql`、`schema.sql.teacher-ready.sql`、`审阅与补强清单-20261202.md`、旧模块测试用例/报告、需求访谈等过程文件移入 `docs/archive/`（不进交付包）。
2. **补齐 `docs/系统测试用例_定稿.md`**：
   - 基线为 `docs/系统测试用例.md`（103 条，保持原文件不动，便于追溯）；格式对齐 `docs/新闻与互动治理测试用例_定稿.md`（文件性质、基线信息、历史沿革、版本与变更明细、关联文件、执行结论）。
   - 修正 TC-A-16-01：改为“先按 `username=sysuser` 过滤定位目标账号，再断言手机号/邮箱脱敏且无明文”，并把 sysuser/sysuser2 子串重叠作为边界说明；其余 102 条不改。
   - TC-C-03-02 保留阻塞标注与补测建议。
   - 用真实接口重跑修正后的 TC-A-16-01 断言，记录复测结果；在定稿与报告中写明“执行版 101/103、1 失败（断言已修正并复测通过）、1 阻塞、Bug 0”，两处口径一致。
3. **逐项核对并产出 `docs/交付核对清单.md`**：表格列“清单项 / 要求文件名 / 实际路径 / 大小或行数 / 版本与日期 / 是否齐全 / 备注”，覆盖：
   - 9 份文档：`SRS.md`、`技术方案设计.md`、`前端详细设计.md`、`用户接口设计.md`、`新闻接口设计.md`、`互动与治理接口设计.md`、`系统测试用例.md`、`系统测试报告.md`、`系统测试用例_定稿.md`
   - `docs/schema.sql`、`client/`、`admin/`、`backend/` 源码、Jar
   - 规范性抽查：SRS 含权限矩阵与第 5 章 34 条验收标准；接口设计覆盖实际 Controller；无 TODO/占位；测试数字一致；注册关闭与 AC-A-03 ⛔ 表述一致；`client`/`admin` 无 mock 假数据、无死代码。
4. **重建 Jar**：用 JDK 17 + Maven `clean package -DskipTests`；记录构建时间与大小；启动新 Jar 验证 `/api/news/list` 正常；复制到 `dist/福软头条-最终交付包/release/`。

### 步骤 3：打包归档提交

1. 在 `E:\作业\作业2\dist\福软头条-最终交付包\` 组装（不要直接压缩整个工作区）：
   ```
   福软头条-最终交付包/
   ├── 交付说明.md      # 项目简介、清单对照表、演示账号、环境要求、启动步骤(MySQL→Jar→静态服务)、演示指引、已知限制(AC-A-03/AC-C-04 不实现)、文档索引
   ├── docs/            # 9 份文档 + schema.sql + 功能演示脚本.md + 功能演示记录.md + 交付核对清单.md
   ├── client/          # C 端页面、style.css、js/
   ├── admin/           # B 端页面、css/、js/
   ├── backend/         # pom.xml + src/ + README.md（不含 target/）
   ├── release/         # furuantoutiao-1.0.0-SNAPSHOT.jar
   ├── scripts/         # 通用启动脚本（用变量/说明替代本机绝对路径）+ 原 bat 作参考
   └── screenshots/     # 仅图片（交付截图 + 前端/B 端演示截图）
   ```
   排除：`tools/`、`.design/`、`.screenshots/`、`.trae-html-share-packages/`、`target/` 中间产物、`*.log`、`*.bak`、`docs/archive/`、`*.miora`、展示用 `.html` 源文件。目标体积 < 60MB。
2. 生成 `dist/福软头条-最终交付包-20261218.zip`（已按课程统一要求命名为 `2606730183-陈胤华-福软头条.zip`）。
3. 校验：解压到临时目录，按清单逐项确认文件存在；从解压目录用 `java -jar release/*.jar` 启动并调 `/api/news/list` 验证；确认包内无本机绝对路径日志、无 `.miora`、无 `tools/`。
4. 输出交付总结：最终清单、zip 路径与大小、SHA256、7 项演示结论、遗留风险。

### 自检标准（全部满足才算完成）

- [ ] 7 项演示真实走通，脚本、记录、截图三者对应
- [ ] 9 份文档齐全且统一在 `docs/`，无 TODO，数字与结论一致
- [ ] `client/`、`admin/`、`backend/`、`schema.sql`、Jar 齐全且页面冒烟通过
- [ ] 解压后的 zip 可按《交付说明》启动并调通接口
- [ ] 未改业务逻辑，未伪造任何测试/演示结果

### 汇报格式

按“步骤 1 / 步骤 2 / 步骤 3 → 核对结论 → 文件变更清单 → 遗留问题”汇报，简洁列结果与路径，不贴大段代码。
