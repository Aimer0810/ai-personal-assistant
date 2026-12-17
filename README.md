# 灵枢 AI — 基于大语言模型的主动式个人助手系统

一个具备 Agent 工具调用能力的个人 AI 助手：多轮对话、原生 Function Calling、SSE 流式回复、RAG 知识库检索、联网搜索、天气/计算/时间工具、每日摘要订阅推送，配套深色玻璃拟态风格的工作台前端。

- 后端：Java 17 + Spring Boot 3.5.0（Maven Wrapper）
- 前端：Vue 3 + Vite 6 + Pinia + axios + marked + highlight.js
- 存储：PostgreSQL 16 + pgvector（生产/完整模式）/ H2 文件库（本地备用模式）、Redis（预留）
- 模型：OpenAI 兼容接口（默认 DeepSeek）；Embedding 默认阿里云百炼 DashScope（text-embedding-v3，1024 维）

---

## 功能一览

| 模块 | 说明 |
|---|---|
| 对话（Chat） | SSE 流式输出、ReAct 多轮工具循环（最多 5 轮）、会话列表/重命名/清空 |
| 知识库（RAG） | 上传文档 → 切分 → Embedding → pgvector 相似度检索；支持 PDF/TXT/MD 等文本抽取，单文件上限 20MB |
| 联网搜索 | 博查（Bocha）搜索 API |
| 天气 | 和风天气（QWeather）实时天气 |
| 计算器 | exp4j 表达式求值（加减乘除、乘方、括号、sqrt/abs/sin/cos/log 等） |
| 时间 | 当前日期时间 |
| 地图 | 高德地图 JS API（周边搜索、路线规划等） |
| 每日摘要与订阅 | 订阅管理、每日 08:00 定时生成摘要并通过订阅推送；支持手动立即推送 `POST /api/push/now` |
| 账号体系 | 注册/登录，BCrypt 密码哈希 + JWT（默认有效期 168 小时） |

内置 Agent 工具（`com.aiassistant.tool.impl`）：`get_current_time`、`calculator`、`get_weather`、`web_search`、`knowledge_search`。新增工具只需实现 `Tool` 接口并加 `@Component`，`ToolRegistry` 会自动发现。

---

## 目录结构

```
.
├── pom.xml                     # 后端 Maven 配置
├── mvnw / mvnw.cmd / .mvn/     # Maven Wrapper
├── docker-compose.yml          # PostgreSQL(pgvector) + Redis
├── docker/pg-init/             # 数据库初始化脚本（启用 vector、pg_trgm 扩展）
├── src/main/java/com/aiassistant/
│   ├── controller/             # REST + SSE 接口
│   ├── service/                # 对话、会话编排
│   ├── agent/                  # ReActLoop、ModelClient、上下文持有
│   ├── tool/                   # Tool 接口、注册中心与各工具实现
│   ├── rag/                    # 文本抽取、切分、Embedding、pgvector 存储与检索
│   ├── push/                   # 订阅与定时推送
│   ├── security/               # JWT 过滤器、当前用户解析
│   ├── config/                 # AI、Agent、安全、Web、Redis 配置
│   ├── entity/ repository/     # JPA 实体与仓库
│   └── dto/
├── src/main/resources/
│   ├── application.yml         # 默认配置（PostgreSQL + Redis）
│   └── application-h2.yml      # H2 备用 profile
├── frontend/                   # Vue 3 前端（页面：首页/对话/知识库/搜索/计算器/天气/地图/摘要/订阅）
├── docs/superpowers/           # 设计与计划文档
├── .env.template               # 环境变量模板（复制为 .env 后填写）
└── data/                       # 本地 H2 数据库文件（已 gitignore）
```

---

## 快速开始

### 1. 前置条件

- JDK 17+
- Node.js 18+（当前使用 v22）
- 方式 A（完整功能）：Docker Desktop，或本机安装 PostgreSQL 16（需 pgvector 扩展）与 Redis

### 2. 配置环境变量

```bash
cp .env.template .env
```

后端通过 `spring-dotenv` 自动加载项目根目录的 `.env`。前端独立读取 `frontend/.env` 或系统环境变量。

| 变量 | 必填 | 说明 |
|---|---|---|
| `AI_BASE_URL` | 是 | OpenAI 兼容接口地址，默认 `https://api.deepseek.com` |
| `AI_API_KEY` | 是 | 对话模型 API Key，不填则对话功能不可用 |
| `AI_MODEL` | 是 | 模型名，如 `deepseek-chat` |
| `QWEATHER_API_KEY` | 否 | 和风天气 Key，不填天气工具返回错误 |
| `BOCHA_API_KEY` | 否 | 博查搜索 Key，不填联网搜索不可用 |
| `EMBEDDING_BASE_URL` | 否 | Embedding 接口，默认 `https://dashscope.aliyuncs.com/compatible-mode/v1` |
| `DASHSCOPE_API_KEY` | 否* | Embedding API Key；不填则 RAG 索引/检索不可用 |
| `EMBEDDING_MODEL` / `EMBEDDING_DIMENSIONS` | 否 | 默认 `text-embedding-v3` / `1024`，需与已建向量表维度一致 |
| `JWT_SECRET` | 生产必填 | 至少 32 字节的随机字符串，不填用内置开发默认值（不安全） |
| `POSTGRES_URL` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | 方式 A | 默认 `jdbc:postgresql://localhost:5432/aiassistant` / `aiassistant` / `aiassistant_dev_pwd` |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | 否 | 预留，当前版本不依赖 |
| 前端地图 Key | 前端 | 高德 JS API Key 与 `securityJsCode` 在 `frontend/index.html` 中，需替换为自己的 |

### 3. 启动依赖（方式 A：完整模式）

```bash
docker compose up -d
```

会启动 PostgreSQL（`pgvector/pgvector:pg16`，脚本自动启用 `vector`、`pg_trgm`）与 Redis。首次初始化需要一点时间，端口映射见 `docker-compose.yml`。

### 4. 启动后端

方式 A（完整功能，需 PostgreSQL + pgvector）：

```bash
./mvnw spring-boot:run
```

方式 B（无 Docker 时的本地备用，使用 H2 文件库 `data/app.mv.db`）：

```bash
SPRING_PROFILES_ACTIVE=h2 ./mvnw spring-boot:run
```

> H2 模式不支持 pgvector，知识库（上传/向量检索）不可用，其余对话与工具功能正常。

默认监听 `8080`。如端口被占用可改用其他端口：

```bash
SPRING_PROFILES_ACTIVE=h2 SERVER_PORT=8081 ./mvnw spring-boot:run
```

Windows PowerShell 写法：`$env:SPRING_PROFILES_ACTIVE="h2"; $env:SERVER_PORT="8081"; .\mvnw.cmd spring-boot:run`

### 5. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问 http://localhost:5173 。Vite 默认将 `/api` 代理到 `http://localhost:8080`；后端不在 8080 时指定目标：

```bash
VITE_API_TARGET=http://localhost:8081 npx vite --port 5173
```

生产构建：`npm run build`，产物在 `frontend/dist`，需由反向代理将 `/api` 转发至后端。

### 6. 首次使用

系统**没有内置账号**，打开页面后在登录页切换到「注册」，用户名 3 位以上、密码 6 位以上，昵称可留空。注册即自动登录。

---

## 接口速览

| 方法 | 路径 | 说明 | 认证 |
|---|---|---|---|
| POST | `/api/auth/register` | 注册 `{username, password, nickname?}` | 公开 |
| POST | `/api/auth/login` | 登录 `{username, password}`，返回 JWT | 公开 |
| GET | `/api/auth/me` | 当前用户信息 | 需要 |
| POST | `/api/chat` | 非流式对话，返回完整 JSON | 公开* |
| GET | `/api/chat/stream` | SSE 流式对话 `?sessionId=&message=` | 公开* |
| GET | `/api/sessions` | 会话列表 | 需要 |
| GET | `/api/chat/{sessionId}/history` | 历史消息 | 需要 |
| PUT | `/api/chat/{sessionId}/rename` | 重命名会话 | 需要 |
| DELETE | `/api/chat/{sessionId}` | 清空会话 | 需要 |
| GET | `/api/tools` | 工具定义列表 | 公开* |
| POST | `/api/tools/{name}/invoke` | 直接调用某个工具 | 需要 |
| POST | `/api/kb/upload` | 上传知识库文档（multipart `file`） | 需要 |
| GET | `/api/kb/documents` | 文档列表 | 需要 |
| DELETE | `/api/kb/documents/{id}` | 删除文档 | 需要 |
| GET | `/api/kb/search?q=` | 知识库检索 | 需要 |
| GET/POST/DELETE/PUT | `/api/subscriptions`、`/api/subscribe`、`/api/subscribe/{id}`、`/api/subscribe/{id}/toggle` | 订阅管理 | 需要 |
| GET | `/api/summaries` | 摘要列表 | 需要 |
| POST | `/api/push/now` | 立即推送一次 | 需要 |

\* `SecurityConfig` 中 `/api/chat/**` 与 `/api/tools` 当前为 `permitAll()`，其余 `/api/**` 需携带 `Authorization: Bearer <token>`。

SSE 事件：`message`（文本增量）、`tool_call`、`tool_result`、`error`、`done`。

---

## 注意事项与已知限制

**安全**
- `.env` 已被 gitignore，**不要提交**任何真实密钥。若曾把 Key 写入模板或历史提交，视为已泄露并立即到对应平台轮换。
- `frontend/index.html` 中硬编码了高德地图 Key 与 `securityJsCode`，属于浏览器端可见信息，请替换为自己的并在控制台配置域名白名单。
- `JWT_SECRET` 有开发默认值，部署到公网前必须通过环境变量覆盖。
- `/api/chat/**` 与 `/api/tools` 未做鉴权，公网部署前建议收紧。
- 知识库上传有大小限制（单文件 20MB，multipart 上限 25MB），但仍建议对外网开放前增加类型与内容校验。

**运行环境**
- 完整功能依赖 Docker 中的 PostgreSQL(pgvector) 与 Embedding Key；H2 模式仅适合本地演示与调试，RAG 知识库不可用。
- 代码中除 `RedisConfig` 注册 `RedisTemplate` 外，当前没有实际 Redis 读写逻辑，Redis 未启动不影响启动与主要功能。
- 8080 常被其他本地服务占用，用 `SERVER_PORT` 改端口后，前端要同步设置 `VITE_API_TARGET`。
- 后端为无状态 HTTP 服务，前端跨域开发依赖 Vite 代理；直接访问 8080 时 CORS 由 `WebConfig` 控制。

**配置行为**
- Agent 单次对话最多 5 轮工具调用（`agent.max-iterations`），单工具超时 10 秒（`agent.tool-timeout-seconds`）。
- 定时推送 cron 为每天 08:00（`PushScheduler`）。
- `EMBEDDING_DIMENSIONS` 必须与数据库 `kb_chunks.embedding` 列维度一致（默认 1024）；更换 Embedding 模型时需同步重建该表，否则检索失败。
- 时区按服务器本地时区（当前开发环境 GMT+8）。
- `application.yml` 默认开启 `ddl-auto: update`，生产环境请改为 `validate` 并配合迁移脚本。

**数据**
- H2 数据文件位于 `data/`，已 gitignore；清除账号或重置数据直接停止后端后删除 `data/*.db`。
- 密码仅存 BCrypt 哈希，无法找回；无内置测试账号。
- 数据库初始化脚本 `docker/pg-init/01-init-extensions.sql` 仅在 PostgreSQL 数据卷首次创建时执行。

---

## 开发文档

- 设计规格：`docs/superpowers/specs/2026-05-22-ai-assistant-design.md`
- 前端视觉升级：`docs/superpowers/specs/2026-05-28-futuristic-ai-workbench-ui-design.md`
- 实施计划：`docs/superpowers/plans/`
