package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class WebSearchTool implements Tool {

    private static final Logger log = LoggerFactory.getLogger(WebSearchTool.class);
    private final ObjectMapper mapper;
    private final WebClient bochaClient;
    private final boolean hasApiKey;

    public WebSearchTool(ObjectMapper mapper, @Value("${search.bocha.api-key:}") String apiKey) {
        this.mapper = mapper;
        this.hasApiKey = apiKey != null && !apiKey.isBlank();
        this.bochaClient = WebClient.builder()
                .baseUrl("https://api.bochaai.com")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String name() { return "web_search"; }

    @Override
    public String description() { return "通过博查搜索引擎搜索互联网信息，支持自然语言查询"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "query", Map.of("type", "string", "description", "搜索内容，支持自然语言，如'洛克王国S2赛季有什么事件'")
        ));
        schema.put("required", List.of("query"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String query = (String) args.get("query");
        if (query == null || query.isBlank()) {
            return ToolResult.fail("搜索词不能为空", "请输入搜索关键词");
        }

        if (!hasApiKey) {
            return ToolResult.fail("未配置搜索API Key", "请配置博查搜索API Key");
        }

        try {
            int count = 10;
            if (args.get("count") instanceof Number n) count = n.intValue();
            count = Math.min(count, 10);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("query", query);
            body.put("count", count);
            body.put("summary", true);
            body.put("freshness", "noLimit");

            String resp = bochaClient.post()
                    .uri("/v1/web-search")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();

            JsonNode root = mapper.readTree(resp);

            // Bocha wraps in data: { "code": 200, "data": { "webPages": { "value": [...] } } }
            JsonNode data = root.get("data");
            if (data == null) {
                log.warn("[Bocha] missing data field");
                return ToolResult.fail("搜索格式异常", "请基于训练知识回答。");
            }
            JsonNode webPages = data.get("webPages");
            if (webPages == null || !webPages.has("value")) {
                log.warn("[Bocha] unexpected response format");
                return ToolResult.fail("搜索格式异常",
                        "关于「" + query + "」暂无搜索结果，请基于训练知识回答。");
            }

            JsonNode results = webPages.get("value");
            if (results.isEmpty()) {
                return ToolResult.fail("未找到结果",
                        "关于「" + query + "」暂无搜索结果，请基于训练知识回答。");
            }

            StringBuilder sb = new StringBuilder();
            int i = 0;
            for (JsonNode item : results) {
                if (i >= count) break;
                String title = item.get("name").asText();
                String snippet = item.has("summary") && !item.get("summary").asText().isEmpty()
                        ? item.get("summary").asText()
                        : item.has("snippet") ? item.get("snippet").asText() : "";
                String url = item.has("url") ? item.get("url").asText() : "";

                sb.append(i + 1).append(". 【").append(title).append("】\n");
                if (!snippet.isEmpty()) sb.append(snippet).append("\n");
                if (!url.isEmpty()) sb.append("来源: ").append(url).append("\n");
                sb.append("\n");
                i++;
            }

            if (sb.isEmpty()) {
                return ToolResult.fail("未找到结果",
                        "关于「" + query + "」暂无搜索结果，请基于训练知识回答。");
            }

            String text = sb.toString().trim();
            String display = text.length() > 2000 ? text.substring(0, 2000) + "..." : text;
            return ToolResult.ok(text, display);

        } catch (Exception e) {
            log.warn("[Bocha] error: {}", e.getMessage());
            return ToolResult.fail("搜索异常: " + e.getMessage(), "搜索服务暂不可用，请基于训练知识回答。");
        }
    }
}
