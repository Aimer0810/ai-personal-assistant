package com.aiassistant.agent;

import com.aiassistant.config.AiConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;

@Component
public class ModelClient {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ModelClient.class);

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

    public Mono<RawResponse> chat(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = buildBody(messages, tools, false);
        return webClient.post()
                .uri("/v1/chat/completions")
                .bodyValue(body)
                .retrieve()
                .onStatus(status -> status.isError(), response ->
                    response.bodyToMono(String.class)
                        .doOnNext(errorBody -> log.error("AI API error ({}): {}", response.statusCode(), errorBody))
                        .then(Mono.error(new RuntimeException("AI API error: " + response.statusCode())))
                )
                .bodyToMono(String.class)
                .map(this::parseResponse);
    }

    public Flux<String> chatStream(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = buildBody(messages, tools, true);
        return webClient.post()
                .uri("/v1/chat/completions")
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(String.class)
                // Bug 6 fix: split batched SSE lines by newlines
                .flatMap(chunk -> Flux.fromArray(chunk.split("\n")))
                .map(String::strip)
                .filter(line -> line.startsWith("data: "))
                .map(line -> line.substring(6).strip())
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

            // Capture reasoning_content for DeepSeek thinking models
            if (message.has("reasoning_content")) {
                resp.reasoningContent = message.get("reasoning_content").asText();
            }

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

    public static class RawResponse {
        public String finishReason;
        public String content;
        public String reasoningContent;
        public List<ToolCall> toolCalls;
    }

    public static class ToolCall {
        public String id;
        public String name;
        public String arguments;
    }
}
