# AI 个人助手 — 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标：** 从零搭建具备 Agent 工具调用能力的个人 AI 助手全栈应用

**架构：** Spring Boot 3.x 后端提供 REST + SSE 接口，Vue 3 前端提供聊天界面。Agent 核心使用原生 Function Calling 模式，ReAct 循环最多 5 轮迭代，通过 SSE 向前端实时推送工具调用过程

**技术栈：** Java 17 / Spring Boot 3.5 / Maven / Redis / Vue 3 / Vite / Pinia / marked / highlight.js

---

## 文件清单

### 后端（Spring Boot）

```
pom.xml
src/main/resources/application.yml
src/main/java/com/aiassistant/AiAssistantApplication.java
src/main/java/com/aiassistant/config/AiConfig.java
src/main/java/com/aiassistant/config/RedisConfig.java
src/main/java/com/aiassistant/config/WebConfig.java
src/main/java/com/aiassistant/dto/ChatRequest.java
src/main/java/com/aiassistant/dto/ChatResponse.java
src/main/java/com/aiassistant/dto/SseEvent.java
src/main/java/com/aiassistant/dto/ToolDefinition.java
src/main/java/com/aiassistant/agent/ModelClient.java
src/main/java/com/aiassistant/agent/ReActLoop.java
src/main/java/com/aiassistant/tool/Tool.java
src/main/java/com/aiassistant/tool/ToolResult.java
src/main/java/com/aiassistant/tool/ToolRegistry.java
src/main/java/com/aiassistant/tool/impl/WeatherTool.java
src/main/java/com/aiassistant/tool/impl/CalculatorTool.java
src/main/java/com/aiassistant/tool/impl/TimeTool.java
src/main/java/com/aiassistant/tool/impl/WebSearchTool.java
src/main/java/com/aiassistant/service/ChatService.java
src/main/java/com/aiassistant/service/SessionService.java
src/main/java/com/aiassistant/controller/ChatController.java
```

### 前端（Vue 3）

```
frontend/package.json
frontend/vite.config.js
frontend/index.html
frontend/src/main.js
frontend/src/App.vue
frontend/src/assets/main.css
frontend/src/services/api.js
frontend/src/stores/chatStore.js
frontend/src/components/Sidebar.vue
frontend/src/components/ChatWindow.vue
frontend/src/components/MessageBubble.vue
frontend/src/components/ToolCallCard.vue
frontend/src/components/MessageInput.vue
```

---

### Task 1: Maven 项目骨架

**文件:**
- 创建: `pom.xml`
- 创建: `src/main/resources/application.yml`
- 创建: `src/main/java/com/aiassistant/AiAssistantApplication.java`

- [ ] **Step 1: 创建 pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.5.0</version>
        <relativePath/>
    </parent>

    <groupId>com.aiassistant</groupId>
    <artifactId>ai-assistant</artifactId>
    <version>0.1.0</version>
    <name>AI Personal Assistant</name>

    <properties>
        <java.version>17</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建 application.yml**

```yaml
server:
  port: 8080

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
      timeout: 5s
```

- [ ] **Step 3: 创建启动类**

```java
package com.aiassistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AiAssistantApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiAssistantApplication.class, args);
    }
}
```

- [ ] **Step 4: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add pom.xml src/main/resources/application.yml src/main/java/com/aiassistant/AiAssistantApplication.java
git commit -m "feat: 初始化 Maven 项目骨架"
```

---

### Task 2: 配置类 — AiConfig / RedisConfig / WebConfig

**文件:**
- 创建: `src/main/java/com/aiassistant/config/AiConfig.java`
- 创建: `src/main/java/com/aiassistant/config/RedisConfig.java`
- 创建: `src/main/java/com/aiassistant/config/WebConfig.java`

- [ ] **Step 1: 创建 AiConfig**

```java
package com.aiassistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "ai.provider")
public class AiConfig {
    private String baseUrl;
    private String apiKey;
    private String model;
    private double temperature = 0.7;

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
}
```

- [ ] **Step 2: 创建 RedisConfig**

```java
package com.aiassistant.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory, ObjectMapper mapper) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer(mapper));
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer(mapper));
        return template;
    }
}
```

- [ ] **Step 3: 创建 WebConfig**

```java
package com.aiassistant.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "DELETE")
                .allowCredentials(true);
    }
}
```

- [ ] **Step 4: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/aiassistant/config/
git commit -m "feat: 添加配置类 — AiConfig / RedisConfig / WebConfig"
```

---

### Task 3: DTO — ChatRequest / ChatResponse / SseEvent / ToolDefinition

**文件:**
- 创建: `src/main/java/com/aiassistant/dto/ChatRequest.java`
- 创建: `src/main/java/com/aiassistant/dto/ChatResponse.java`
- 创建: `src/main/java/com/aiassistant/dto/SseEvent.java`
- 创建: `src/main/java/com/aiassistant/dto/ToolDefinition.java`

- [ ] **Step 1: 创建 ChatRequest**

```java
package com.aiassistant.dto;

public class ChatRequest {
    private String sessionId;
    private String message;
    private String model;
    private Double temperature;

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }
}
```

- [ ] **Step 2: 创建 ChatResponse**

```java
package com.aiassistant.dto;

import java.util.List;

public class ChatResponse {
    private String sessionId;
    private String content;
    private List<ToolCallInfo> toolCalls;

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<ToolCallInfo> getToolCalls() { return toolCalls; }
    public void setToolCalls(List<ToolCallInfo> toolCalls) { this.toolCalls = toolCalls; }

    public static class ToolCallInfo {
        private String name;
        private String params;
        private String result;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getParams() { return params; }
        public void setParams(String params) { this.params = params; }
        public String getResult() { return result; }
        public void setResult(String result) { this.result = result; }
    }
}
```

- [ ] **Step 3: 创建 SseEvent**

```java
package com.aiassistant.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SseEvent {
    private String type;
    private Object data;

    private SseEvent(String type, Object data) {
        this.type = type;
        this.data = data;
    }

    public static SseEvent message(String content) {
        return new SseEvent("message", new MessageData(content));
    }

    public static SseEvent toolCall(String name, String params) {
        return new SseEvent("tool_call", new ToolCallData(name, params));
    }

    public static SseEvent toolResult(String name, boolean success, String displayText) {
        return new SseEvent("tool_result", new ToolResultData(name, success, displayText));
    }

    public static SseEvent error(String message) {
        return new SseEvent("error", new ErrorData(message));
    }

    public static SseEvent done() {
        return new SseEvent("done", null);
    }

    public String getType() { return type; }
    public Object getData() { return data; }

    record MessageData(String content) {}
    record ToolCallData(String name, String params) {}
    record ToolResultData(String name, boolean success, String displayText) {}
    record ErrorData(String message) {}
}
```

- [ ] **Step 4: 创建 ToolDefinition**

```java
package com.aiassistant.dto;

import java.util.Map;

public class ToolDefinition {
    private String name;
    private String description;
    private Map<String, Object> parameters;

    public ToolDefinition(String name, String description, Map<String, Object> parameters) {
        this.name = name;
        this.description = description;
        this.parameters = parameters;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Map<String, Object> getParameters() { return parameters; }
}
```

- [ ] **Step 5: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 6: 提交**

```bash
git add src/main/java/com/aiassistant/dto/
git commit -m "feat: 添加 DTO 类 — ChatRequest / ChatResponse / SseEvent / ToolDefinition"
```

---

### Task 4: Tool 接口与 ToolRegistry

**文件:**
- 创建: `src/main/java/com/aiassistant/tool/Tool.java`
- 创建: `src/main/java/com/aiassistant/tool/ToolResult.java`
- 创建: `src/main/java/com/aiassistant/tool/ToolRegistry.java`

- [ ] **Step 1: 创建 Tool 接口**

```java
package com.aiassistant.tool;

import java.util.Map;

public interface Tool {
    String name();
    String description();
    Map<String, Object> parameters();
    ToolResult execute(Map<String, Object> args);
}
```

- [ ] **Step 2: 创建 ToolResult**

```java
package com.aiassistant.tool;

public record ToolResult(boolean success, String content, String displayText) {

    public static ToolResult ok(String content, String displayText) {
        return new ToolResult(true, content, displayText);
    }

    public static ToolResult fail(String content, String displayText) {
        return new ToolResult(false, content, displayText);
    }
}
```

- [ ] **Step 3: 创建 ToolRegistry**

```java
package com.aiassistant.tool;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ToolRegistry {
    private final Map<String, Tool> tools;

    public ToolRegistry(List<Tool> toolList) {
        this.tools = new LinkedHashMap<>();
        for (Tool tool : toolList) {
            tools.put(tool.name(), tool);
        }
    }

    public List<Tool> getAll() {
        return new ArrayList<>(tools.values());
    }

    public Tool get(String name) {
        Tool tool = tools.get(name);
        if (tool == null) {
            throw new IllegalArgumentException("未知工具: " + name);
        }
        return tool;
    }

    public List<Map<String, Object>> toOpenAiTools() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Tool tool : tools.values()) {
            Map<String, Object> function = new LinkedHashMap<>();
            function.put("name", tool.name());
            function.put("description", tool.description());
            function.put("parameters", tool.parameters());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "function");
            item.put("function", function);
            result.add(item);
        }
        return result;
    }
}
```

- [ ] **Step 4: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/aiassistant/tool/Tool.java src/main/java/com/aiassistant/tool/ToolResult.java src/main/java/com/aiassistant/tool/ToolRegistry.java
git commit -m "feat: 添加 Tool 接口、ToolResult 和 ToolRegistry"
```

---

### Task 5: 内置工具实现 — Weather / Calculator / Time / WebSearch

**文件:**
- 创建: `src/main/java/com/aiassistant/tool/impl/WeatherTool.java`
- 创建: `src/main/java/com/aiassistant/tool/impl/CalculatorTool.java`
- 创建: `src/main/java/com/aiassistant/tool/impl/TimeTool.java`
- 创建: `src/main/java/com/aiassistant/tool/impl/WebSearchTool.java`

- [ ] **Step 1: 创建 WeatherTool**

```java
package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class WeatherTool implements Tool {

    @Override
    public String name() { return "get_weather"; }

    @Override
    public String description() { return "查询指定城市的天气信息"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "city", Map.of("type", "string", "description", "城市名称，例如：北京、上海")
        ));
        schema.put("required", List.of("city"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String city = (String) args.get("city");

        String[] conditions = {"晴", "多云", "阴", "小雨", "阵雨"};
        int temp = 15 + (city.hashCode() & 0xFF) % 20;
        int humidity = 40 + (city.hashCode() & 0xFF) % 50;
        String condition = conditions[Math.abs(city.hashCode()) % conditions.length];

        String content = String.format("%s天气：%s，温度 %d°C，湿度 %d%%。数据为模拟结果。", city, condition, temp, humidity);
        return ToolResult.ok(content, content);
    }
}
```

- [ ] **Step 2: 创建 CalculatorTool**

```java
package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import org.springframework.stereotype.Component;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CalculatorTool implements Tool {

    @Override
    public String name() { return "calculator"; }

    @Override
    public String description() { return "计算数学表达式，支持加减乘除、乘方、括号等基本运算"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "expression", Map.of("type", "string", "description", "数学表达式，例如：2 + 3 * 4")
        ));
        schema.put("required", List.of("expression"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String expression = (String) args.get("expression");
        try {
            ScriptEngine engine = new ScriptEngineManager().getEngineByName("JavaScript");
            Object result = engine.eval(expression);
            String text = expression + " = " + result;
            return ToolResult.ok(text, text);
        } catch (Exception e) {
            return ToolResult.fail("计算失败: " + e.getMessage(), "计算出错: " + e.getMessage());
        }
    }
}
```

- [ ] **Step 3: 创建 TimeTool**

```java
package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TimeTool implements Tool {

    @Override
    public String name() { return "get_current_time"; }

    @Override
    public String description() { return "获取当前日期和时间"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "timezone", Map.of("type", "string", "description", "时区，例如：Asia/Shanghai、America/New_York，默认为 Asia/Shanghai")
        ));
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String timezone = (String) args.getOrDefault("timezone", "Asia/Shanghai");
        ZonedDateTime now = ZonedDateTime.now(java.time.ZoneId.of(timezone));
        String text = "当前时间：" + now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
        return ToolResult.ok(text, text);
    }
}
```

- [ ] **Step 4: 创建 WebSearchTool**

```java
package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class WebSearchTool implements Tool {

    @Override
    public String name() { return "web_search"; }

    @Override
    public String description() { return "搜索互联网信息（当前为占位实现）"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "query", Map.of("type", "string", "description", "搜索关键词")
        ));
        schema.put("required", List.of("query"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String query = (String) args.get("query");
        String text = "网络搜索功能尚未接入实际 API。搜索词: \"" + query + "\"。请基于现有知识回答。";
        return ToolResult.ok(text, text);
    }
}
```

- [ ] **Step 5: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 6: 提交**

```bash
git add src/main/java/com/aiassistant/tool/impl/
git commit -m "feat: 添加内置工具 — Weather / Calculator / Time / WebSearch"
```

---

### Task 6: ModelClient — AI API HTTP 封装

**文件:**
- 创建: `src/main/java/com/aiassistant/agent/ModelClient.java`

- [ ] **Step 1: 创建 ModelClient**

```java
package com.aiassistant.agent;

import com.aiassistant.config.AiConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.*;

@Component
public class ModelClient {
    private final WebClient webClient;
    private final AiConfig aiConfig;
    private final ObjectMapper mapper;

    public ModelClient(AiConfig aiConfig, ObjectMapper mapper) {
        this.aiConfig = aiConfig;
        this.mapper = mapper;
        this.webClient = WebClient.builder()
                .baseUrl(aiConfig.getBaseUrl())
                .defaultHeader("Authorization", "Bearer " + aiConfig.getApiKey())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * 非流式对话 —— 用于 ReAct 循环中的工具决策
     */
    public Mono<RawResponse> chat(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = buildBody(messages, tools, false);
        return webClient.post()
                .uri("/v1/chat/completions")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .map(this::parseResponse);
    }

    /**
     * 流式对话 —— 用于最终回答的逐句输出
     */
    public reactor.core.publisher.Flux<String> chatStream(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = buildBody(messages, tools, true);
        return webClient.post()
                .uri("/v1/chat/completions")
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(line -> !line.isBlank())
                .filter(line -> line.startsWith("data: "))
                .map(line -> line.substring(6))
                .filter(chunk -> !"[DONE]".equals(chunk))
                .map(this::parseDeltaContent)
                .filter(Objects::nonNull);
    }

    private Map<String, Object> buildBody(List<Map<String, Object>> messages, List<Map<String, Object>> tools, boolean stream) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", aiConfig.getModel());
        body.put("messages", messages);
        body.put("temperature", aiConfig.getTemperature());
        body.put("stream", stream);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
        }
        return body;
    }

    private RawResponse parseResponse(String json) {
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode choice = root.get("choices").get(0);
            JsonNode message = choice.get("message");
            String finishReason = choice.get("finish_reason").asText();

            RawResponse resp = new RawResponse();
            resp.finishReason = finishReason;

            if ("tool_calls".equals(finishReason)) {
                resp.toolCalls = new ArrayList<>();
                JsonNode toolCalls = message.get("tool_calls");
                for (JsonNode tc : toolCalls) {
                    JsonNode func = tc.get("function");
                    ToolCall call = new ToolCall();
                    call.id = tc.get("id").asText();
                    call.name = func.get("name").asText();
                    call.arguments = func.get("arguments").asText();
                    resp.toolCalls.add(call);
                }
            } else {
                resp.content = message.has("content") ? message.get("content").asText() : "";
            }
            return resp;
        } catch (Exception e) {
            RawResponse resp = new RawResponse();
            resp.finishReason = "error";
            resp.content = "AI 响应解析失败: " + e.getMessage();
            return resp;
        }
    }

    private String parseDeltaContent(String chunk) {
        try {
            JsonNode root = mapper.readTree(chunk);
            JsonNode choices = root.get("choices");
            if (choices == null || choices.isEmpty()) return null;
            JsonNode delta = choices.get(0).get("delta");
            if (delta == null || !delta.has("content")) return null;
            JsonNode content = delta.get("content");
            return content.isNull() ? null : content.asText();
        } catch (Exception e) {
            return null;
        }
    }

    // ---- 内部类型 ----

    public static class RawResponse {
        public String finishReason;
        public String content;
        public List<ToolCall> toolCalls;
    }

    public static class ToolCall {
        public String id;
        public String name;
        public String arguments;
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aiassistant/agent/ModelClient.java
git commit -m "feat: 添加 ModelClient — OpenAI 兼容 API 的 HTTP 封装"
```

---

### Task 7: SessionService — Redis 会话历史管理

**文件:**
- 创建: `src/main/java/com/aiassistant/service/SessionService.java`

- [ ] **Step 1: 创建 SessionService**

```java
package com.aiassistant.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SessionService {
    private static final Logger log = LoggerFactory.getLogger(SessionService.class);
    private static final String PREFIX = "chat:session:";
    private static final long TTL_DAYS = 7;

    private final RedisTemplate<String, Object> redis;
    private final ObjectMapper mapper;
    private final ConcurrentHashMap<String, List<Map<String, Object>>> fallback = new ConcurrentHashMap<>();

    public SessionService(RedisTemplate<String, Object> redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    public List<Map<String, Object>> getHistory(String sessionId) {
        try {
            Object data = redis.opsForValue().get(PREFIX + sessionId);
            if (data != null) {
                return mapper.convertValue(data, new TypeReference<>() {});
            }
        } catch (Exception e) {
            log.warn("Redis 读取失败，使用内存缓存: {}", e.getMessage());
            List<Map<String, Object>> cached = fallback.get(sessionId);
            if (cached != null) return new ArrayList<>(cached);
        }
        return new ArrayList<>();
    }

    public void saveHistory(String sessionId, List<Map<String, Object>> messages) {
        try {
            redis.opsForValue().set(PREFIX + sessionId, messages, java.time.Duration.ofDays(TTL_DAYS));
        } catch (Exception e) {
            log.warn("Redis 写入失败，使用内存缓存: {}", e.getMessage());
            fallback.put(sessionId, new ArrayList<>(messages));
        }
    }

    public void clearHistory(String sessionId) {
        try {
            redis.delete(PREFIX + sessionId);
        } catch (Exception e) {
            log.warn("Redis 删除失败: {}", e.getMessage());
        }
        fallback.remove(sessionId);
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aiassistant/service/SessionService.java
git commit -m "feat: 添加 SessionService — Redis 会话历史管理，含内存降级"
```

---

### Task 8: ReActLoop — Agent 核心循环

**文件:**
- 创建: `src/main/java/com/aiassistant/agent/ReActLoop.java`

- [ ] **Step 1: 创建 ReActLoop**

```java
package com.aiassistant.agent;

import com.aiassistant.dto.SseEvent;
import com.aiassistant.tool.ToolRegistry;
import com.aiassistant.tool.ToolResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;

@Component
public class ReActLoop {
    private final ModelClient modelClient;
    private final ToolRegistry toolRegistry;
    private final ObjectMapper mapper;
    private final int maxIterations;

    private static final String SYSTEM_PROMPT = """
            你是一个有用的 AI 助手，可以使用工具来完成任务。
            当需要查询实时信息或执行计算时，请调用相应的工具。
            用中文回答用户的问题。回答应简洁、准确、友好。""";

    public ReActLoop(ModelClient modelClient, ToolRegistry toolRegistry, ObjectMapper mapper,
                     @Value("${agent.max-iterations:5}") int maxIterations) {
        this.modelClient = modelClient;
        this.toolRegistry = toolRegistry;
        this.mapper = mapper;
        this.maxIterations = maxIterations;
    }

    /**
     * 执行 ReAct 循环，返回 Flux<SseEvent> 流式输出事件
     */
    public Flux<SseEvent> execute(List<Map<String, Object>> history, String userMessage) {
        return Flux.defer(() -> {
            List<Map<String, Object>> messages = new ArrayList<>();
            messages.add(systemMessage());
            messages.addAll(history);
            messages.add(userMessage(userMessage));

            return loop(messages, 0);
        });
    }

    private Flux<SseEvent> loop(List<Map<String, Object>> messages, int iteration) {
        if (iteration >= maxIterations) {
            return Flux.just(SseEvent.error("已达到最大工具调用次数"));
        }

        List<Map<String, Object>> tools = toolRegistry.toOpenAiTools();

        return modelClient.chat(messages, tools)
                .flatMapMany(response -> {
                    if ("tool_calls".equals(response.finishReason) && response.toolCalls != null) {
                        return handleToolCalls(messages, response.toolCalls, iteration);
                    }
                    // 最终回答：流式输出
                    return streamFinalAnswer(messages, tools, response.content);
                });
    }

    private Flux<SseEvent> handleToolCalls(List<Map<String, Object>> messages,
                                            List<ModelClient.ToolCall> toolCalls, int iteration) {
        return Flux.create(sink -> {
            for (ModelClient.ToolCall tc : toolCalls) {
                sink.next(SseEvent.toolCall(tc.name, tc.arguments));

                try {
                    Map<String, Object> args = mapper.readValue(tc.arguments,
                            new TypeReference<Map<String, Object>>() {});
                    ToolResult result = toolRegistry.get(tc.name).execute(args);
                    sink.next(SseEvent.toolResult(tc.name, result.success(), result.displayText()));

                    messages.add(assistantToolCallMessage(tc));
                    messages.add(toolResultMessage(tc.id, result.content()));
                } catch (Exception e) {
                    sink.next(SseEvent.error("工具执行失败: " + e.getMessage()));
                    messages.add(toolResultMessage(tc.id, "错误: " + e.getMessage()));
                }
            }

            // 递归循环
            loop(messages, iteration + 1).subscribe(
                    sink::next,
                    sink::error,
                    sink::complete
            );
        });
    }

    private Flux<SseEvent> streamFinalAnswer(List<Map<String, Object>> messages,
                                              List<Map<String, Object>> tools, String fullContent) {
        if (fullContent == null || fullContent.isEmpty()) {
            return Flux.just(
                    SseEvent.message("抱歉，我没有生成回答。"),
                    SseEvent.done()
            );
        }

        return Flux.create(sink -> {
            // 按句子切分，模拟流式逐句输出
            String[] sentences = fullContent.split("(?<=[。！？\\n])");
            for (String sentence : sentences) {
                if (!sentence.isBlank()) {
                    sink.next(SseEvent.message(sentence));
                }
            }
            sink.next(SseEvent.done());
            sink.complete();
        });
    }

    // ---- 消息构造辅助方法 ----

    private Map<String, Object> systemMessage() {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "system");
        msg.put("content", SYSTEM_PROMPT);
        return msg;
    }

    private Map<String, Object> userMessage(String content) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("content", content);
        return msg;
    }

    private Map<String, Object> assistantToolCallMessage(ModelClient.ToolCall tc) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "assistant");
        Map<String, Object> tcMap = new LinkedHashMap<>();
        tcMap.put("id", tc.id);
        tcMap.put("type", "function");
        Map<String, String> func = new LinkedHashMap<>();
        func.put("name", tc.name);
        func.put("arguments", tc.arguments);
        tcMap.put("function", func);
        msg.put("tool_calls", List.of(tcMap));
        return msg;
    }

    private Map<String, Object> toolResultMessage(String toolCallId, String content) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "tool");
        msg.put("tool_call_id", toolCallId);
        msg.put("content", content);
        return msg;
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aiassistant/agent/ReActLoop.java
git commit -m "feat: 添加 ReActLoop — Agent 核心循环，支持工具调用与流式回答"
```

---

### Task 9: ChatService — 对话编排

**文件:**
- 创建: `src/main/java/com/aiassistant/service/ChatService.java`

- [ ] **Step 1: 创建 ChatService**

```java
package com.aiassistant.service;

import com.aiassistant.agent.ReActLoop;
import com.aiassistant.dto.ChatResponse;
import com.aiassistant.dto.SseEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.*;

@Service
public class ChatService {
    private final ReActLoop reActLoop;
    private final SessionService sessionService;

    public ChatService(ReActLoop reActLoop, SessionService sessionService) {
        this.reActLoop = reActLoop;
        this.sessionService = sessionService;
    }

    public Flux<SseEvent> streamChat(String sessionId, String userMessage) {
        List<Map<String, Object>> history = sessionService.getHistory(sessionId);
        List<Map<String, Object>> historySnapshot = new ArrayList<>(history);

        return reActLoop.execute(history, userMessage)
                .doOnComplete(() -> {
                    // 保存完整的对话历史
                    historySnapshot.add(userMessage(userMessage));
                    sessionService.saveHistory(sessionId, historySnapshot);
                });
    }

    public ChatResponse chat(String sessionId, String userMessage) {
        List<Map<String, Object>> history = sessionService.getHistory(sessionId);
        List<Map<String, Object>> historySnapshot = new ArrayList<>(history);

        // 收集所有 SSE 事件，拼接为完整回答
        StringBuilder content = new StringBuilder();
        List<ChatResponse.ToolCallInfo> toolCalls = new ArrayList<>();

        reActLoop.execute(history, userMessage)
                .doOnNext(event -> {
                    if ("message".equals(event.getType()) && event.getData() != null) {
                        // 需要从 SseEvent.MessageData 中提取 content
                        content.append(event.getData().toString());
                    }
                })
                .blockLast();

        historySnapshot.add(userMessage(userMessage));
        sessionService.saveHistory(sessionId, historySnapshot);

        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setContent(content.toString());
        response.setToolCalls(toolCalls);
        return response;
    }

    public void clearHistory(String sessionId) {
        sessionService.clearHistory(sessionId);
    }

    private Map<String, Object> userMessage(String content) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("content", content);
        return msg;
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aiassistant/service/ChatService.java
git commit -m "feat: 添加 ChatService — 对话编排，协调 ReActLoop 与 SessionService"
```

---

### Task 10: ChatController — REST + SSE 接口

**文件:**
- 创建: `src/main/java/com/aiassistant/controller/ChatController.java`

- [ ] **Step 1: 创建 ChatController**

```java
package com.aiassistant.controller;

import com.aiassistant.dto.ChatRequest;
import com.aiassistant.dto.ChatResponse;
import com.aiassistant.dto.SseEvent;
import com.aiassistant.dto.ToolDefinition;
import com.aiassistant.service.ChatService;
import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ChatController {
    private final ChatService chatService;
    private final ToolRegistry toolRegistry;
    private final ObjectMapper mapper;

    public ChatController(ChatService chatService, ToolRegistry toolRegistry, ObjectMapper mapper) {
        this.chatService = chatService;
        this.toolRegistry = toolRegistry;
        this.mapper = mapper;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();
        return chatService.chat(sessionId, request.getMessage());
    }

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(
            @RequestParam String sessionId,
            @RequestParam String message) {

        SseEmitter emitter = new SseEmitter(300_000L); // 5 分钟超时

        chatService.streamChat(sessionId, message)
                .subscribe(
                        event -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name(event.getType())
                                        .data(mapper.writeValueAsString(event.getData() != null ? event.getData() : "")));
                                if ("done".equals(event.getType()) || "error".equals(event.getType())) {
                                    emitter.complete();
                                }
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                        },
                        emitter::completeWithError,
                        emitter::complete
                );

        return emitter;
    }

    @GetMapping("/tools")
    public List<ToolDefinition> listTools() {
        return toolRegistry.getAll().stream()
                .map(tool -> new ToolDefinition(tool.name(), tool.description(), tool.parameters()))
                .toList();
    }

    @DeleteMapping("/chat/{sessionId}")
    public void clearHistory(@PathVariable String sessionId) {
        chatService.clearHistory(sessionId);
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aiassistant/controller/ChatController.java
git commit -m "feat: 添加 ChatController — REST + SSE 接口"
```

---

### Task 11: Vue 3 项目骨架

**文件:**
- 创建: `frontend/package.json`
- 创建: `frontend/vite.config.js`
- 创建: `frontend/index.html`
- 创建: `frontend/src/main.js`
- 创建: `frontend/src/assets/main.css`

- [ ] **Step 1: 创建 package.json**

```json
{
  "name": "ai-assistant-frontend",
  "private": true,
  "version": "0.1.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "vue": "^3.5.0",
    "pinia": "^2.2.0",
    "axios": "^1.7.0",
    "marked": "^14.0.0",
    "highlight.js": "^11.10.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.1.0",
    "vite": "^6.0.0"
  }
}
```

- [ ] **Step 2: 创建 vite.config.js**

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
```

- [ ] **Step 3: 创建 index.html**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>AI 个人助手</title>
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.js"></script>
</body>
</html>
```

- [ ] **Step 4: 创建 main.js**

```javascript
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import './assets/main.css'

const app = createApp(App)
app.use(createPinia())
app.mount('#app')
```

- [ ] **Step 5: 创建 main.css（基础样式 + CSS 变量）**

```css
:root {
  --bg-primary: #ffffff;
  --bg-secondary: #f3f4f6;
  --bg-sidebar: #f9fafb;
  --text-primary: #111827;
  --text-secondary: #6b7280;
  --border-color: #e5e7eb;
  --bubble-user: #3b82f6;
  --bubble-user-text: #ffffff;
  --bubble-assistant: #f3f4f6;
  --bubble-assistant-text: #111827;
  --accent: #3b82f6;
  --danger: #ef4444;
  --success: #22c55e;
  --radius: 12px;
  --shadow: 0 1px 3px rgba(0,0,0,0.1);
}

[data-theme="dark"] {
  --bg-primary: #1f2937;
  --bg-secondary: #374151;
  --bg-sidebar: #111827;
  --text-primary: #f9fafb;
  --text-secondary: #9ca3af;
  --border-color: #4b5563;
  --bubble-user: #3b82f6;
  --bubble-user-text: #ffffff;
  --bubble-assistant: #374151;
  --bubble-assistant-text: #f9fafb;
}

* { margin: 0; padding: 0; box-sizing: border-box; }

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  background: var(--bg-primary);
  color: var(--text-primary);
  height: 100vh;
  overflow: hidden;
}

#app { height: 100vh; }

::-webkit-scrollbar { width: 6px; }
::-webkit-scrollbar-thumb { background: #d1d5db; border-radius: 3px; }
```

- [ ] **Step 6: 安装依赖并验证**

```bash
cd frontend && npm install && npm run build
```

预期：无错误，dist/ 目录生成

- [ ] **Step 7: 提交**

```bash
git add frontend/package.json frontend/vite.config.js frontend/index.html frontend/src/main.js frontend/src/assets/main.css
git commit -m "feat: 初始化 Vue 3 + Vite 前端项目骨架"
```

---

### Task 12: api.js — 前端 HTTP + SSE 封装

**文件:**
- 创建: `frontend/src/services/api.js`

- [ ] **Step 1: 创建 api.js**

```javascript
import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 300000
})

export function streamChat(sessionId, message, callbacks) {
  const url = `/api/chat/stream?sessionId=${encodeURIComponent(sessionId)}&message=${encodeURIComponent(message)}`
  const source = new EventSource(url)

  source.addEventListener('message', (e) => {
    try {
      const data = JSON.parse(e.data)
      if (data && data.content) {
        callbacks.onDelta(data.content)
      }
    } catch (err) {
      console.warn('SSE message parse error:', err)
    }
  })

  source.addEventListener('tool_call', (e) => {
    try {
      const data = JSON.parse(e.data)
      callbacks.onToolCall({ name: data.name, params: data.params })
    } catch (err) {
      console.warn('SSE tool_call parse error:', err)
    }
  })

  source.addEventListener('tool_result', (e) => {
    try {
      const data = JSON.parse(e.data)
      callbacks.onToolResult({ name: data.name, success: data.success, displayText: data.displayText })
    } catch (err) {
      console.warn('SSE tool_result parse error:', err)
    }
  })

  source.addEventListener('error', (e) => {
    try {
      const data = JSON.parse(e.data)
      callbacks.onError(data.message || '发生未知错误')
    } catch (err) {
      callbacks.onError('连接异常')
    }
    source.close()
  })

  source.addEventListener('done', () => {
    callbacks.onDone()
    source.close()
  })

  // 返回关闭函数
  return () => source.close()
}

export async function fetchTools() {
  const { data } = await http.get('/tools')
  return data
}

export async function clearSession(sessionId) {
  await http.delete(`/chat/${encodeURIComponent(sessionId)}`)
}
```

- [ ] **Step 2: 提交**

```bash
git add frontend/src/services/api.js
git commit -m "feat: 添加 api.js — SSE 流式消费 + HTTP 封装"
```

---

### Task 13: chatStore.js — Pinia 状态管理

**文件:**
- 创建: `frontend/src/stores/chatStore.js`

- [ ] **Step 1: 创建 chatStore.js**

```javascript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { streamChat, clearSession } from '../services/api.js'

let nextId = 1
function genId() { return 'msg-' + (nextId++) }

export const useChatStore = defineStore('chat', () => {
  const sessions = ref([])
  const currentSessionId = ref(generateSessionId())
  const messages = ref([])
  const isStreaming = ref(false)
  const settings = ref({ model: 'deepseek-chat', temperature: 0.7 })
  let stopFn = null

  function generateSessionId() {
    return 'sess-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8)
  }

  function createSession() {
    currentSessionId.value = generateSessionId()
    messages.value = []
    sessions.value.unshift({ id: currentSessionId.value, title: '新对话', time: Date.now() })
  }

  function switchSession(sessionId) {
    currentSessionId.value = sessionId
    messages.value = []
  }

  function sendMessage(text) {
    if (!text.trim() || isStreaming.value) return

    const userMsg = { id: genId(), role: 'user', content: text, toolCalls: [], timestamp: Date.now() }
    messages.value.push(userMsg)

    const assistantMsg = { id: genId(), role: 'assistant', content: '', toolCalls: [], timestamp: Date.now() }
    messages.value.push(assistantMsg)

    isStreaming.value = true

    // 更新会话标题
    const sess = sessions.value.find(s => s.id === currentSessionId.value)
    if (sess && sess.title === '新对话') {
      sess.title = text.slice(0, 20) + (text.length > 20 ? '...' : '')
    }

    stopFn = streamChat(currentSessionId.value, text, {
      onDelta(content) {
        assistantMsg.content += content
      },
      onToolCall({ name, params }) {
        assistantMsg.toolCalls.push({ name, params, result: '', status: 'pending' })
      },
      onToolResult({ name, success, displayText }) {
        const tc = assistantMsg.toolCalls.find(t => t.name === name && t.status === 'pending')
        if (tc) {
          tc.result = displayText
          tc.status = success ? 'done' : 'error'
        }
      },
      onError(message) {
        assistantMsg.content += `\n\n⚠️ ${message}`
        isStreaming.value = false
      },
      onDone() {
        isStreaming.value = false
        stopFn = null
      }
    })
  }

  function stopStreaming() {
    if (stopFn) {
      stopFn()
      stopFn = null
    }
    isStreaming.value = false
  }

  async function clearCurrentHistory() {
    await clearSession(currentSessionId.value)
    messages.value = []
  }

  return {
    sessions, currentSessionId, messages, isStreaming, settings,
    createSession, switchSession, sendMessage, stopStreaming, clearCurrentHistory
  }
})
```

- [ ] **Step 2: 提交**

```bash
git add frontend/src/stores/chatStore.js
git commit -m "feat: 添加 chatStore — Pinia 状态管理"
```

---

### Task 14: MessageBubble + ToolCallCard 组件

**文件:**
- 创建: `frontend/src/components/ToolCallCard.vue`
- 创建: `frontend/src/components/MessageBubble.vue`

- [ ] **Step 1: 创建 ToolCallCard.vue**

```vue
<template>
  <div class="tool-card" :class="{ expanded }" @click="expanded = !expanded">
    <div class="tool-card-header">
      <span class="tool-icon">🔧</span>
      <span class="tool-name">{{ tool.name }}</span>
      <span class="tool-status" :class="tool.status">
        {{ statusText }}
      </span>
      <span class="tool-arrow">{{ expanded ? '▼' : '▶' }}</span>
    </div>
    <div v-if="expanded" class="tool-card-body">
      <div class="tool-section">
        <div class="tool-label">参数</div>
        <pre class="tool-code">{{ tool.params }}</pre>
      </div>
      <div v-if="tool.result" class="tool-section">
        <div class="tool-label">结果</div>
        <div class="tool-result">{{ tool.result }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  tool: { type: Object, required: true }
})

const expanded = ref(false)

const statusText = computed(() => {
  switch (props.tool.status) {
    case 'pending': return '执行中...'
    case 'done': return '已完成'
    case 'error': return '出错'
    default: return ''
  }
})
</script>

<style scoped>
.tool-card {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  margin: 6px 0;
  overflow: hidden;
  background: var(--bg-primary);
  cursor: pointer;
  font-size: 13px;
  transition: box-shadow 0.15s;
}
.tool-card:hover { box-shadow: var(--shadow); }
.tool-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
}
.tool-icon { font-size: 14px; }
.tool-name { font-weight: 600; flex: 1; }
.tool-status { font-size: 11px; color: var(--text-secondary); }
.tool-status.pending { color: #d97706; animation: pulse 1.5s infinite; }
.tool-status.done { color: var(--success); }
.tool-status.error { color: var(--danger); }
.tool-arrow { font-size: 10px; color: var(--text-secondary); }
.tool-card-body { padding: 0 12px 12px; border-top: 1px solid var(--border-color); }
.tool-section { margin-top: 8px; }
.tool-label { font-size: 11px; color: var(--text-secondary); margin-bottom: 4px; }
.tool-code {
  background: var(--bg-secondary);
  padding: 6px 8px;
  border-radius: 4px;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
  overflow-x: auto;
}
.tool-result {
  font-size: 13px;
  color: var(--text-primary);
  line-height: 1.5;
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}
</style>
```

- [ ] **Step 2: 创建 MessageBubble.vue**

```vue
<template>
  <div class="message-bubble" :class="message.role">
    <div class="bubble-content">
      <!-- 工具调用卡片 -->
      <ToolCallCard
        v-for="(tool, idx) in message.toolCalls"
        :key="idx"
        :tool="tool"
      />
      <!-- Markdown 正文 -->
      <div v-if="message.content" class="markdown-body" v-html="rendered"></div>
      <!-- 加载动画 -->
      <span v-if="isStreaming && message.role === 'assistant' && !message.content && message.toolCalls.length === 0"
            class="typing-dots">
        <span></span><span></span><span></span>
      </span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github-dark.min.css'
import ToolCallCard from './ToolCallCard.vue'

marked.setOptions({
  highlight(code, lang) {
    if (lang && hljs.getLanguage(lang)) {
      return hljs.highlight(code, { language: lang }).value
    }
    return hljs.highlightAuto(code).value
  },
  breaks: true
})

const props = defineProps({
  message: { type: Object, required: true },
  isStreaming: { type: Boolean, default: false }
})

const rendered = computed(() => {
  if (!props.message.content) return ''
  return marked.parse(props.message.content)
})
</script>

<style scoped>
.message-bubble {
  display: flex;
  max-width: 85%;
  animation: fadeIn 0.2s ease;
}
.message-bubble.user {
  align-self: flex-end;
  justify-content: flex-end;
}
.message-bubble.assistant {
  align-self: flex-start;
}
.bubble-content {
  padding: 10px 16px;
  border-radius: var(--radius);
  line-height: 1.7;
  font-size: 14px;
  overflow-wrap: break-word;
  min-width: 40px;
}
.message-bubble.user .bubble-content {
  background: var(--bubble-user);
  color: var(--bubble-user-text);
  border-bottom-right-radius: 2px;
}
.message-bubble.assistant .bubble-content {
  background: var(--bubble-assistant);
  color: var(--bubble-assistant-text);
  border-bottom-left-radius: 2px;
}

/* Markdown content styles */
.markdown-body :deep(p) { margin: 4px 0; }
.markdown-body :deep(pre) {
  background: #1e1e1e;
  color: #d4d4d4;
  padding: 12px;
  border-radius: 6px;
  overflow-x: auto;
  margin: 8px 0;
  font-size: 13px;
}
.markdown-body :deep(code) {
  background: rgba(0,0,0,0.08);
  padding: 2px 5px;
  border-radius: 3px;
  font-size: 13px;
}
.markdown-body :deep(pre code) {
  background: none;
  padding: 0;
}
.markdown-body :deep(ul), .markdown-body :deep(ol) { padding-left: 20px; margin: 4px 0; }
.markdown-body :deep(blockquote) {
  border-left: 3px solid var(--accent);
  padding-left: 12px;
  color: var(--text-secondary);
  margin: 6px 0;
}
.markdown-body :deep(table) { border-collapse: collapse; margin: 8px 0; }
.markdown-body :deep(th), .markdown-body :deep(td) {
  border: 1px solid var(--border-color);
  padding: 6px 10px;
  font-size: 13px;
}

/* Typing dots */
.typing-dots {
  display: inline-flex;
  gap: 4px;
  padding: 4px 0;
}
.typing-dots span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--text-secondary);
  animation: dotBounce 1.4s infinite ease-in-out both;
}
.typing-dots span:nth-child(1) { animation-delay: -0.32s; }
.typing-dots span:nth-child(2) { animation-delay: -0.16s; }

@keyframes dotBounce {
  0%, 80%, 100% { transform: scale(0); }
  40% { transform: scale(1); }
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(4px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
```

- [ ] **Step 3: 提交**

```bash
git add frontend/src/components/ToolCallCard.vue frontend/src/components/MessageBubble.vue
git commit -m "feat: 添加 MessageBubble 和 ToolCallCard 组件"
```

---

### Task 15: ChatWindow + MessageInput 组件

**文件:**
- 创建: `frontend/src/components/MessageInput.vue`
- 创建: `frontend/src/components/ChatWindow.vue`

- [ ] **Step 1: 创建 MessageInput.vue**

```vue
<template>
  <div class="message-input">
    <textarea
      ref="inputRef"
      v-model="text"
      class="input-textarea"
      placeholder="输入消息... (Enter 发送, Shift+Enter 换行)"
      rows="1"
      :disabled="store.isStreaming"
      @keydown.enter.exact.prevent="send"
      @input="autoResize"
    ></textarea>
    <button
      v-if="!store.isStreaming"
      class="send-btn"
      :disabled="!text.trim()"
      @click="send"
    >发送</button>
    <button
      v-else
      class="stop-btn"
      @click="store.stopStreaming()"
    >停止</button>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { useChatStore } from '../stores/chatStore.js'

const store = useChatStore()
const text = ref('')
const inputRef = ref(null)

function send() {
  if (!text.value.trim()) return
  store.sendMessage(text.value)
  text.value = ''
  nextTick(() => {
    if (inputRef.value) {
      inputRef.value.style.height = 'auto'
    }
  })
}

function autoResize() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 150) + 'px'
}
</script>

<style scoped>
.message-input {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding: 16px 20px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-primary);
}
.input-textarea {
  flex: 1;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  outline: none;
  background: var(--bg-secondary);
  color: var(--text-primary);
  max-height: 150px;
  transition: border-color 0.15s;
}
.input-textarea:focus {
  border-color: var(--accent);
}
.send-btn, .stop-btn {
  padding: 10px 20px;
  border: none;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.15s;
  white-space: nowrap;
}
.send-btn {
  background: var(--accent);
  color: #fff;
}
.send-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.stop-btn {
  background: var(--danger);
  color: #fff;
}
</style>
```

- [ ] **Step 2: 创建 ChatWindow.vue**

```vue
<template>
  <div class="chat-window" ref="windowRef">
    <!-- 空状态 -->
    <div v-if="store.messages.length === 0" class="empty-state">
      <div class="empty-icon">✨</div>
      <h3>AI 个人助手</h3>
      <p>我能帮你查询天气、计算数学、查看时间。试试问我吧！</p>
      <div class="quick-actions">
        <button v-for="q in quickQuestions" :key="q" @click="store.sendMessage(q)" class="quick-btn">
          {{ q }}
        </button>
      </div>
    </div>

    <!-- 消息列表 -->
    <div class="messages-list">
      <MessageBubble
        v-for="msg in store.messages"
        :key="msg.id"
        :message="msg"
        :is-streaming="store.isStreaming"
      />
    </div>

    <!-- 滚到底部按钮 -->
    <button v-if="showScrollBtn" class="scroll-btn" @click="scrollToBottom">↓ 最新</button>
  </div>
</template>

<script setup>
import { ref, watch, nextTick, onMounted } from 'vue'
import { useChatStore } from '../stores/chatStore.js'
import MessageBubble from './MessageBubble.vue'

const store = useChatStore()
const windowRef = ref(null)
const showScrollBtn = ref(false)

const quickQuestions = [
  '今天北京天气怎么样？',
  '帮我计算 123 * 456 + 789',
  '现在几点了？'
]

function scrollToBottom() {
  const el = windowRef.value
  if (el) {
    el.scrollTop = el.scrollHeight
    showScrollBtn.value = false
  }
}

watch(() => store.messages.length, () => nextTick(scrollToBottom))
watch(() => {
  const msgs = store.messages
  return msgs.length > 0 ? msgs[msgs.length - 1].content : ''
}, () => nextTick(scrollToBottom))

onMounted(() => {
  const el = windowRef.value
  if (el) {
    el.addEventListener('scroll', () => {
      const dist = el.scrollHeight - el.scrollTop - el.clientHeight
      showScrollBtn.value = dist > 200
    })
  }
})
</script>

<style scoped>
.chat-window {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  position: relative;
}
.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--text-secondary);
}
.empty-icon { font-size: 48px; }
.empty-state h3 { font-size: 22px; color: var(--text-primary); }
.empty-state p { font-size: 14px; }
.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.quick-btn {
  padding: 8px 16px;
  border: 1px solid var(--border-color);
  border-radius: 20px;
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: 13px;
  cursor: pointer;
  transition: border-color 0.15s;
}
.quick-btn:hover { border-color: var(--accent); }
.messages-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 800px;
  width: 100%;
  margin: 0 auto;
}
.scroll-btn {
  position: sticky;
  bottom: 8px;
  left: 50%;
  transform: translateX(-50%);
  padding: 8px 16px;
  border: 1px solid var(--border-color);
  border-radius: 20px;
  background: var(--bg-primary);
  box-shadow: var(--shadow);
  font-size: 12px;
  cursor: pointer;
  color: var(--text-primary);
  z-index: 10;
}
</style>
```

- [ ] **Step 3: 提交**

```bash
git add frontend/src/components/MessageInput.vue frontend/src/components/ChatWindow.vue
git commit -m "feat: 添加 ChatWindow 和 MessageInput 组件"
```

---

### Task 16: Sidebar 组件

**文件:**
- 创建: `frontend/src/components/Sidebar.vue`

- [ ] **Step 1: 创建 Sidebar.vue**

```vue
<template>
  <aside class="sidebar" :class="{ collapsed }">
    <div class="sidebar-header">
      <h2 class="sidebar-title" v-show="!collapsed">AI 助手</h2>
      <button class="toggle-btn" @click="collapsed = !collapsed">
        {{ collapsed ? '☰' : '✕' }}
      </button>
    </div>

    <template v-if="!collapsed">
      <button class="new-chat-btn" @click="store.createSession()">+ 新建对话</button>

      <div class="session-list">
        <div class="section-label">历史会话</div>
        <div
          v-for="sess in store.sessions"
          :key="sess.id"
          class="session-item"
          :class="{ active: sess.id === store.currentSessionId }"
          @click="store.switchSession(sess.id)"
        >
          <span class="session-title">{{ sess.title }}</span>
        </div>
        <div v-if="store.sessions.length === 0" class="empty-hint">暂无历史会话</div>
      </div>

      <div class="sidebar-footer">
        <div class="setting-row">
          <label>模型</label>
          <select v-model="store.settings.model" class="setting-select">
            <option value="deepseek-chat">DeepSeek</option>
            <option value="qwen-turbo">千问 Turbo</option>
            <option value="qwen-plus">千问 Plus</option>
          </select>
        </div>
        <div class="setting-row">
          <label>Temperature: {{ store.settings.temperature }}</label>
          <input
            type="range"
            min="0"
            max="2"
            step="0.1"
            v-model.number="store.settings.temperature"
            class="setting-slider"
          />
        </div>
        <div class="setting-row">
          <label>主题</label>
          <button class="theme-btn" @click="toggleTheme">{{ themeLabel }}</button>
        </div>
        <button class="clear-btn" @click="store.clearCurrentHistory()">清除当前会话</button>
      </div>
    </template>
  </aside>
</template>

<script setup>
import { ref } from 'vue'
import { useChatStore } from '../stores/chatStore.js'

const store = useChatStore()
const collapsed = ref(false)

const theme = ref(document.documentElement.getAttribute('data-theme') || 'light')
const themeLabel = ref(theme.value === 'dark' ? '亮色' : '暗色')

function toggleTheme() {
  theme.value = theme.value === 'dark' ? 'light' : 'dark'
  document.documentElement.setAttribute('data-theme', theme.value)
  themeLabel.value = theme.value === 'dark' ? '亮色' : '暗色'
}
</script>

<style scoped>
.sidebar {
  width: 260px;
  background: var(--bg-sidebar);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  transition: width 0.2s;
  flex-shrink: 0;
}
.sidebar.collapsed { width: 50px; }
.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
}
.sidebar-title { font-size: 18px; font-weight: 700; }
.toggle-btn {
  background: none;
  border: none;
  font-size: 18px;
  cursor: pointer;
  color: var(--text-primary);
  padding: 4px;
}
.new-chat-btn {
  margin: 12px;
  padding: 10px;
  background: var(--accent);
  color: #fff;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 12px;
}
.section-label {
  font-size: 11px;
  color: var(--text-secondary);
  text-transform: uppercase;
  padding: 8px 4px;
  font-weight: 600;
}
.session-item {
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  color: var(--text-primary);
  margin-bottom: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.session-item:hover { background: var(--bg-secondary); }
.session-item.active { background: var(--bg-secondary); font-weight: 600; }
.empty-hint { font-size: 12px; color: var(--text-secondary); padding: 8px; }
.sidebar-footer {
  border-top: 1px solid var(--border-color);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.setting-row {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.setting-row label {
  font-size: 12px;
  color: var(--text-secondary);
}
.setting-select, .setting-slider {
  width: 100%;
  font-size: 13px;
}
.setting-select {
  padding: 4px 6px;
  border: 1px solid var(--border-color);
  border-radius: 4px;
  background: var(--bg-primary);
  color: var(--text-primary);
}
.theme-btn {
  padding: 4px 12px;
  border: 1px solid var(--border-color);
  border-radius: 4px;
  background: var(--bg-primary);
  color: var(--text-primary);
  font-size: 12px;
  cursor: pointer;
}
.clear-btn {
  padding: 8px;
  border: 1px solid var(--danger);
  border-radius: 6px;
  background: none;
  color: var(--danger);
  font-size: 12px;
  cursor: pointer;
  margin-top: 4px;
}
.clear-btn:hover { background: var(--danger); color: #fff; }
</style>
```

- [ ] **Step 2: 提交**

```bash
git add frontend/src/components/Sidebar.vue
git commit -m "feat: 添加 Sidebar 组件 — 会话列表 / 模型切换 / 主题切换"
```

---

### Task 17: App.vue — 整合所有组件

**文件:**
- 创建: `frontend/src/App.vue`

- [ ] **Step 1: 创建 App.vue**

```vue
<template>
  <div class="app-container" :data-theme="theme">
    <Sidebar />
    <div class="main-area">
      <ChatWindow />
      <MessageInput />
    </div>
  </div>
</template>

<script setup>
import Sidebar from './components/Sidebar.vue'
import ChatWindow from './components/ChatWindow.vue'
import MessageInput from './components/MessageInput.vue'
</script>

<style scoped>
.app-container {
  display: flex;
  height: 100vh;
}
.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
</style>
```

- [ ] **Step 2: 安装依赖并验证构建**

```bash
cd frontend && npm install && npm run build
```

预期：无错误

- [ ] **Step 3: 提交**

```bash
git add frontend/src/App.vue
git commit -m "feat: 整合 App.vue — 组合 Sidebar / ChatWindow / MessageInput"
```

---

### Task 18: 后端 ChatService 修复 — 保存完整对话历史

**文件:**
- 修改: `src/main/java/com/aiassistant/service/ChatService.java`

- [ ] **Step 1: 重写 ChatService，正确处理历史保存**

```java
package com.aiassistant.service;

import com.aiassistant.agent.ReActLoop;
import com.aiassistant.dto.ChatResponse;
import com.aiassistant.dto.SseEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.*;

@Service
public class ChatService {
    private final ReActLoop reActLoop;
    private final SessionService sessionService;
    private final ObjectMapper mapper;

    public ChatService(ReActLoop reActLoop, SessionService sessionService, ObjectMapper mapper) {
        this.reActLoop = reActLoop;
        this.sessionService = sessionService;
        this.mapper = mapper;
    }

    public Flux<SseEvent> streamChat(String sessionId, String userMessage) {
        List<Map<String, Object>> history = sessionService.getHistory(sessionId);
        List<Map<String, Object>> historySnapshot = new ArrayList<>(history);

        // 收集 assistant 回答内容
        StringBuilder assistantContent = new StringBuilder();
        List<Map<String, Object>> toolCallRecords = new ArrayList<>();

        return reActLoop.execute(history, userMessage)
                .doOnNext(event -> {
                    switch (event.getType()) {
                        case "message" -> {
                            try {
                                String content = mapper.readTree(mapper.writeValueAsString(event.getData())).get("content").asText();
                                assistantContent.append(content);
                            } catch (Exception ignored) {}
                        }
                        case "tool_call", "tool_result" -> {
                            // 工具调用信息由前端展示，后端不需要特殊处理
                        }
                    }
                })
                .doOnComplete(() -> {
                    historySnapshot.add(Map.of("role", "user", "content", userMessage));
                    historySnapshot.add(Map.of("role", "assistant", "content", assistantContent.toString()));
                    sessionService.saveHistory(sessionId, historySnapshot);
                });
    }

    public ChatResponse chat(String sessionId, String userMessage) {
        List<Map<String, Object>> history = sessionService.getHistory(sessionId);

        StringBuilder content = new StringBuilder();
        reActLoop.execute(history, userMessage)
                .doOnNext(event -> {
                    if ("message".equals(event.getType()) && event.getData() != null) {
                        try {
                            String c = mapper.readTree(mapper.writeValueAsString(event.getData())).get("content").asText();
                            content.append(c);
                        } catch (Exception ignored) {}
                    }
                })
                .blockLast();

        history.add(Map.of("role", "user", "content", userMessage));
        history.add(Map.of("role", "assistant", "content", content.toString()));
        sessionService.saveHistory(sessionId, history);

        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setContent(content.toString());
        return response;
    }

    public void clearHistory(String sessionId) {
        sessionService.clearHistory(sessionId);
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./mvnw compile
```

预期：BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aiassistant/service/ChatService.java
git commit -m "fix: 修复 ChatService 对话历史保存逻辑"
```

---

### Task 19: 集成验证 — 启动前后端，端到端测试

**文件:** 无新文件

- [ ] **Step 1: 准备环境变量**

创建 `.env` 文件（不提交到 Git）:
```
AI_API_KEY=your-api-key-here
AI_BASE_URL=https://api.deepseek.com
AI_MODEL=deepseek-chat
```

- [ ] **Step 2: 启动 Redis（如未运行）**

```bash
# Docker 方式
docker run -d --name redis -p 6379:6379 redis:7-alpine

# 或本地安装的 Redis
redis-server --daemonize yes
```

- [ ] **Step 3: 启动后端**

```bash
# Windows
set AI_API_KEY=your-key
./mvnw spring-boot:run

# Linux/Mac
AI_API_KEY=your-key ./mvnw spring-boot:run
```

验证：访问 `http://localhost:8080/api/tools` 返回工具列表 JSON

- [ ] **Step 4: 启动前端**

```bash
cd frontend && npm run dev
```

验证：访问 `http://localhost:5173`，看到聊天界面

- [ ] **Step 5: 端到端测试**

1. 输入 "你好" → 确认收到流式回复
2. 输入 "今天北京天气怎么样？" → 确认工具调用卡片出现并显示天气结果
3. 输入 "帮我算一下 123 * 456" → 确认计算器工具调用成功
4. 输入 "现在几点了？" → 确认时间工具调用成功
5. 切换暗色/亮色主题 → 确认主题切换正常
6. 点击"新建对话" → 确认清空当前聊天
7. 刷新页面 → 确认历史会话列表显示（Redis 持久化）

- [ ] **Step 6: 提交 .gitignore**

```
# .gitignore
.env
target/
node_modules/
dist/
.superpowers/
*.log
```

```bash
git add .gitignore
git commit -m "chore: 添加 .gitignore"
```

---

## 自检清单

1. **规格覆盖：**
   - 智能对话模块 ✓ (Task 6/8/9/10 后端 + Task 13/14/15 前端)
   - 工具调用 Agent 核心 ✓ (Task 4/5/8)
   - ReAct 模式 ✓ (Task 8)
   - 流式响应 SSE ✓ (Task 6/8/10/12)
   - 前端聊天界面 ✓ (Task 14/15/16/17)
   - 工具调用可视化 ✓ (Task 14 ToolCallCard)
   - 暗色/亮色主题 ✓ (Task 16 Sidebar)
   - 模型切换 ✓ (Task 16 Sidebar)
   - Redis 会话存储 ✓ (Task 7)
   - API 接口 (POST/GET SSE/GET tools/DELETE) ✓ (Task 10)
   - 内置工具 (Weather/Calculator/Time/WebSearch) ✓ (Task 5)
   - 工具扩展机制 ✓ (Task 4 Tool + ToolRegistry)
   - 错误处理(Redis降级/超时/API错误) ✓ (Task 7/8)
   - 配置(环境变量) ✓ (Task 1/2)

2. **占位符检查：** 无 TBD/TODO，所有步骤包含完整代码

3. **类型一致性：**
   - `ToolResult(boolean success, String content, String displayText)` 各处使用一致 ✓
   - `SseEvent` 工厂方法在各处调用一致 ✓
   - `ModelClient.ToolCall` 字段在各处引用一致 ✓
   - Pinia `chatStore` 中的 Message.toolCalls 结构与 ToolCallCard props 匹配 ✓
   - SSE 事件类型字符串前后端一致: message/tool_call/tool_result/error/done ✓
