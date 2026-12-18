# 福软头条后端（backend）

福软头条校园新闻门户的后端服务：Spring Boot 3.3.5 + MyBatis-Plus 3.5.9 + MySQL 8 + JWT（HS256），端口 `8080`，包根 `com.furuan.toutiao`。

## 1. 环境要求

| 项目 | 要求 |
| --- | --- |
| JDK | 17（Lombok 注解处理需要 JDK 17；不建议使用 JDK 24） |
| Maven | 3.9.x |
| MySQL | 8.x，库 `furuantoutiao`，字符集 `utf8mb4` |
| 网络 | 前端 Axios 通过 CDN 加载（axios 1.7.9），页面访问需要可解析该 CDN |

## 2. 数据库初始化

1. 启动 MySQL 8（默认 `127.0.0.1:3306`）。
2. 执行建表脚本：[`../docs/schema.sql`](../docs/schema.sql)（创建库 `furuantoutiao` 与 6 张表：`user`、`category`、`news`、`comment`、`favorite`、`audit_record`，并写入 5 个栏目种子）。
3. 数据源配置位于 `src/main/resources/application.yml`，默认 `root / root123456`，可按实际环境修改；生产环境建议通过环境变量 `JWT_SECRET` 注入 JWT 密钥。

> 仅 6 张表，表名无 `t_` 前缀；无 `scheduled_time` 字段，无版本表。

## 3. 编译与启动

在 `backend/` 目录执行（确保 `JAVA_HOME` 指向 JDK 17）：

```bash
mvn clean package -DskipTests
java -jar target/furuantoutiao-1.0.0-SNAPSHOT.jar
```

或直接使用交付包 `release/furuantoutiao-1.0.0-SNAPSHOT.jar` 与 `scripts/` 下的通用启动脚本。

启动成功后验证：

```text
GET http://127.0.0.1:8080/api/news/list  →  {"code":0,"message":"ok",...}
```

> 本服务只提供 REST 接口，不托管前端静态页面；C 端与 B 端页面通过 5500 静态服务访问（见项目根目录 `client/`、`admin/` 与交付说明）。

## 4. 配置说明（application.yml）

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `server.port` | `8080` | 服务端口 |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/furuantoutiao?...` | 数据库连接 |
| `spring.datasource.username` / `password` | `root` / `root123456` | 数据库账号密码（按环境修改） |
| `jwt.secret` | `${JWT_SECRET:...}` | HS256 签名密钥，长度不少于 32 字节 |
| `jwt.expire-seconds` | `7200` | Token 有效期 2 小时 |

## 5. 代码结构

```text
src/main/java/com/furuan/toutiao/
├─ Application.java
├─ common/        Result、BusinessException、GlobalExceptionHandler
├─ config/        CorsConfig、JwtUtil、PasswordConfig
├─ controller/    UserController、AdminAuthController、UserAdminController、NewsController、
│                 CommentController、AdminCommentController、CollectionController、
│                 CategoryController、DashboardController
├─ dto/           请求参数与查询行对象
├─ entity/        User、Category、News、Comment、Favorite
├─ mapper/        MyBatis-Plus Mapper 与聚合 SQL
├─ service/impl/  业务实现（登录锁定、新闻状态机、评论敏感词、收藏切换、看板聚合等）
└─ vo/            响应对象
src/main/resources/application.yml
```

## 6. 鉴权与状态约定

- 鉴权：JWT HS256 无状态，Token 放在请求头 `Authorization: Bearer <token>`；验签后回查 `user.status`，非 `ENABLED` 返回 401“请先登录”并校验当前角色。
- 响应：成功 `{"code":0,"message":"...","data":...}`；失败 HTTP 状态码与 `code` 一致，结构 `{"code":<HTTP状态码>,"message":"...","data":null}`。
- 新闻状态：`DRAFT / PENDING / REJECTED / APPROVED / SCHEDULED / PUBLISHED / TAKEN_DOWN`（全大写）；审核通过只到 `APPROVED`，发布需单独调用 `POST /api/news/{id}/publish`。
- 写操作需通过 `JwtUtil` 校验登录与角色；审核仅 `AUDITOR`/`ADMIN`，发布仅 `ADMIN`，内容编辑不可审核。

## 7. 接口清单（实际 Controller）

| 分组 | 方法与路径 |
| --- | --- |
| 用户 | `POST /api/user/register`、`POST /api/user/login` |
| 后台账号注册 | `POST /api/admin/register`（系统已有 ADMIN 时返回 403，仅无管理员的本机初始化可用） |
| 新闻 | `POST /api/news/add`、`POST /api/news/submit/{id}`、`POST /api/news/audit/{id}`、`POST /api/news/{id}/publish`、`POST /api/news/offline/{id}`、`GET /api/news/list`、`GET /api/news/mine`、`GET /api/news/detail/{id}` |
| 评论 | `POST /api/comment/add`、`GET /api/comment/list/{newsId}`、`GET /api/comment/mine`、`DELETE /api/comment/{id}` |
| 评论治理 | `GET /api/admin/comments`、`DELETE /api/admin/comments/{id}`、`PUT /api/admin/comments/{id}/block` |
| 收藏 | `POST /api/collection/toggle` |
| 栏目 | `GET /api/category/list`、`POST /api/category/add`、`PUT /api/category/update/{id}`、`DELETE /api/category/delete/{id}` |
| 账号管理 | `GET /api/user/list`、`POST /api/user/create`、`PUT /api/user/status/{id}`、`PUT /api/user/role/{id}` |
| 看板 | `GET /api/admin/dashboard`（仅 ADMIN） |

详细字段与规则见 `docs/` 下接口设计文档及 2026-12-18 补充的“实际实现接口对照”章节。

## 8. 已知限制（SRS V2.3 统一口径）

- AC-A-03 定时发布 **明确不实现**：无 `scheduled_time` 字段、无 `@Scheduled` 调度任务，`publishMode` 仅允许 `IMMEDIATE`，其他值返回 400。
- AC-C-04 图形验证码 **本期不实现**（后续版本），登录仅校验用户名与密码。
- 后台自助注册在系统已有 ADMIN 后关闭，新账号由管理员在后台创建。
- 系统测试结论见 `docs/系统测试报告.md` 与 `docs/系统测试用例_定稿.md`（执行版 103 条：通过 101、失败 1 已修正断言并复测通过、阻塞 1、Bug 0；34 条 GWT 覆盖 100%）。
