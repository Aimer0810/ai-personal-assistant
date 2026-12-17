# AI 个人助手 — 设计规格

> 2026-05-22 | Java 17+ / Spring Boot 3.x / Vue 3 + Vite / Redis / OpenAI 兼容 API

## 1. 概述

构建一个具备 Agent 工具调用能力的个人 AI 助手。系统支持多轮对话、基于原生 Function Calling 的动态工具执行、SSE 流式响应，并提供带实时工具调用可视化的 Vue 3 聊天界面。

## 2. 关键决策

| 决策 | 选择 | 理由 |
|---|---|---|
| AI 协议 | 原生 Function Calling (tool_calls) | DeepSeek/千问已支持，无需额外框架依赖 |
| HTTP 客户端 | 手动封装（不用 Spring AI） | 完全掌控请求/响应，调试透明 |
| 流式传输 | SSE (SseEmitter) | 单向服务端→客户端，简单，浏览器原生支持 |
| 会话存储 | Redis | 持久化，支持分布式，自带 TTL |
| 构建工具 | Maven | 用户偏好 |
| 模型配置 | 环境变量：AI_BASE_URL / AI_API_KEY / AI_MODEL | 按部署环境配置，默认指向 DeepSeek |

## 3. 系统架构

```
浏览器 (Vue 3 :5173)  ←── HTTP/SSE ──→  Spring Boot (:8080)
                                              ├── Controller (REST + SSE)
                                              ├── Service (Chat, Session)
                                              ├── Agent 核心 (ReActLoop)
                                              └── Tool 注册中心 (Weather, Calculator, Time, Search)
                                              │
                              Redis (:6379) ──┤  会话历史
                              AI API ──────────┘  DeepSeek / 千问
```

## 4. 后端设计

### 4.1 包结构

```
com.aiassistant
├── controller/     ChatController（POST /api/chat、GET /api/chat/stream、GET /api/tools、DELETE /api/chat/{sessionId}）
├── service/        ChatService（对话编排）、SessionService（Redis 历史管理）
├── agent/          ReActLoop（核心循环）、ModelClient（AI API HTTP 封装）
├── tool/           Tool（接口）、ToolRegistry、ToolResult、WeatherTool、CalculatorTool、TimeTool、WebSearchTool
├── config/         AiConfig、RedisConfig、WebConfig（CORS）
└── dto/            ChatRequest、ChatResponse、SseEvent、ToolDefinition
```

### 4.2 核心接口

```java
public interface Tool {
    String name();
    String description();
    Map<String,Object> parameters();  // JSON Schema 格式
    ToolResult execute(Map<String,Object> args);
}

public record ToolResult(boolean success, String content, String displayText) {}

@Component
public class ToolRegistry {
    // 所有实现 Tool 接口的 Bean 自动注入
    private final Map<String,Tool> tools;
    public List<Tool> getAll();
    public Tool get(String name);
    public List<Map<String,Object>> toOpenAiTools(); // 转为 OpenAI function 格式
}
```

### 4.3 ReAct 循环

```
用户输入
  → 构造请求（system prompt + 工具列表 + 历史记录 + 用户消息）
  → POST /v1/chat/completions（携带 tools 参数，stream=true）
  → 判断 finish_reason：
      tool_calls → 解析 → 执行工具 → 推送 tool_call + tool_result SSE 事件
                 → 回填到消息列表 → 循环（最多 5 次）
      stop       → 流式推送文本增量 SSE message 事件 → 推送 done → 保存到 Redis
```

### 4.4 SSE 事件类型

| 事件 | 数据 | 前端行为 |
|---|---|---|
| `message` | `{content: "增量文本"}` | 追加到当前助手气泡 |
| `tool_call` | `{name, params}` | 创建加载中的工具调用卡片 |
| `tool_result` | `{name, success, displayText}` | 更新卡片为完成状态 |
| `error` | `{message}` | 显示错误提示 |
| `done` | `{}` | 标记消息完成，关闭 EventSource |

### 4.5 配置

```yaml
ai:
  provider:
    base-url: ${AI_BASE_URL:https://api.deepseek.com}
    api-key: ${AI_API_KEY:}
    model: ${AI_MODEL:deepseek-chat}
    temperature: 0.7

agent:
  max-iterations: 5
  tool-timeout-seconds: 10

spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
```

## 5. 前端设计

### 5.1 组件树

```
App.vue
├── Sidebar.vue          会话列表、新建对话、模型/温度选择器
└── .main-area
    ├── ChatWindow.vue    可滚动的消息列表
    │   ├── MessageBubble.vue × N    用户/助手气泡、Markdown、代码高亮
    │   │   └── ToolCallCard.vue × N  工具名称、参数/结果、加载→完成动画
    │   └── 滚动到底部按钮
    └── MessageInput.vue  文本输入框、发送/停止按钮
```

### 5.2 状态管理（Pinia — chatStore）

```js
state: {
  sessions: Session[],           // 所有会话
  currentSessionId: string,      // 当前会话
  messages: Message[],           // 当前会话消息
  isStreaming: boolean,          // 是否正在流式输出
  settings: { model, temperature }
}

// Message 结构
{
  id, role: "user"|"assistant",
  content: string,          // Markdown 格式
  toolCalls: [{ name, params, result, status: "pending"|"done"|"error" }],
  timestamp
}
```

### 5.3 SSE 消费（api.js）

- `EventSource` 连接 `GET /api/chat/stream?sessionId=...&message=...`
- 监听 5 种事件：message、tool_call、tool_result、error、done
- 收到 `done` 后关闭连接并保存状态
- 流式输出期间禁用输入框；停止按钮可提前断开连接

### 5.4 UI 特性

- 用户气泡（蓝色、右对齐）/ 助手气泡（灰色、左对齐）
- Markdown 渲染（marked.js）+ 代码高亮（highlight.js）
- ToolCallCard：可折叠，展示参数→结果流程，带动画加载指示器
- 侧边栏：会话切换、模型下拉菜单、温度滑块
- 暗色/亮色主题切换
- 响应式：移动端隐藏侧边栏

## 6. API 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/chat | 非流式对话（返回完整 JSON） |
| GET | /api/chat/stream | SSE 流式对话（查询参数：sessionId, message） |
| GET | /api/tools | 获取可用工具列表及定义 |
| DELETE | /api/chat/{sessionId} | 清除会话历史 |

## 7. 内置工具（第一批）

1. **WeatherTool** — 模拟天气数据（城市→温度/天气/湿度）
2. **CalculatorTool** — 安全计算数学表达式
3. **TimeTool** — 获取当前日期时间
4. **WebSearchTool** — 网络搜索占位（桩实现）

## 8. 扩展：新增工具

1. 创建类实现 `Tool` 接口
2. 添加 `@Component` 注解
3. ToolRegistry 通过 Spring 注入自动发现
4. 无需其他改动——自动出现在 /api/tools 并发送给 AI

## 9. 错误处理

- 工具超时：10 秒/工具，推送 error 事件，继续循环
- AI API 错误：推送 error SSE 事件，结束流
- Redis 不可用：记录警告日志，降级到内存 Map 存储
- 工具参数无效：ToolResult(success=false, ...)，AI 收到错误信息后自行修正
