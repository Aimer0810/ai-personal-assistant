package com.aiassistant.agent;

import com.aiassistant.agent.ModelClient.RawResponse;
import com.aiassistant.agent.ModelClient.ToolCall;
import com.aiassistant.dto.SseEvent;
import com.aiassistant.tool.ToolRegistry;
import com.aiassistant.tool.ToolResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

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
            用中文回答用户的问题。回答应简洁、准确、友好。

            【重要】每次收到工具返回的结果后，必须立即基于结果回答用户，不要再调用工具。
            回答时要充分展开搜索结果中的每条信息，用分段、列表、加粗等方式呈现丰富内容，不要只给一行标题。
            一次对话中最多调用工具1-2次。""";

    public ReActLoop(ModelClient modelClient, ToolRegistry toolRegistry, ObjectMapper mapper,
                     @Value("${agent.max-iterations:5}") int maxIterations) {
        this.modelClient = modelClient;
        this.toolRegistry = toolRegistry;
        this.mapper = mapper;
        this.maxIterations = maxIterations;
    }

    public Flux<SseEvent> execute(List<Map<String, Object>> history, String userMessage) {
        return execute(history, userMessage, null);
    }

    public Flux<SseEvent> execute(List<Map<String, Object>> history, String userMessage, Long userId) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(systemMessage());
        messages.addAll(history);
        messages.add(userMessage(userMessage));
        return loop(messages, 0, userId);
    }

    private Flux<SseEvent> loop(List<Map<String, Object>> messages, int iteration, Long userId) {
        if (iteration >= maxIterations) {
            return Flux.just(SseEvent.error("已达到最大工具调用次数"));
        }

        List<Map<String, Object>> tools = toolRegistry.toOpenAiTools();

        return modelClient.chat(messages, tools)
                .flatMapMany(response -> {
                    if ("tool_calls".equals(response.finishReason) && response.toolCalls != null
                            && !response.toolCalls.isEmpty()) {
                        return handleToolCalls(messages, response.toolCalls, response.reasoningContent, iteration, userId);
                    }
                    return streamFinalAnswer(response.content);
                });
    }

    private Flux<SseEvent> handleToolCalls(List<Map<String, Object>> messages,
                                            List<ToolCall> toolCalls, String reasoningContent, int iteration, Long userId) {
        // Build ONE assistant message containing ALL tool calls, including reasoning_content
        Map<String, Object> assistantMsg = buildAssistantToolCallMessage(toolCalls, reasoningContent);
        messages.add(assistantMsg);

        return Flux.fromIterable(toolCalls)
                .concatMap(tc -> executeSingleTool(tc, userId))
                .collectList()
                .flatMapMany(results -> {
                    // Add tool result messages AFTER all tools execute (Bug 1 fix)
                    for (int i = 0; i < results.size(); i++) {
                        messages.add(toolResultMessage(toolCalls.get(i).id, results.get(i)));
                    }
                    // Continue loop (Bug 3 fix: no manual subscribe, use reactive operators)
                    return loop(messages, iteration + 1, userId);
                });
    }

    private Mono<String> executeSingleTool(ToolCall tc, Long userId) {
        return Mono.fromCallable(() -> {
            try {
                AgentContextHolder.setUserId(userId);
                Map<String, Object> args = mapper.readValue(tc.arguments,
                        new TypeReference<Map<String, Object>>() {});
                ToolResult result = toolRegistry.get(tc.name).execute(args);
                return result.content();
            } catch (Exception e) {
                return "错误: " + e.getMessage();
            } finally {
                AgentContextHolder.clear();
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private Flux<SseEvent> streamFinalAnswer(String fullContent) {
        if (fullContent == null || fullContent.isEmpty()) {
            return Flux.just(
                    SseEvent.message("抱歉，我没有生成回答。"),
                    SseEvent.done()
            );
        }
        return Flux.create(sink -> {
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

    // Build ONE assistant message with ALL tool_calls, preserving reasoning_content for thinking models
    private Map<String, Object> buildAssistantToolCallMessage(List<ToolCall> toolCalls, String reasoningContent) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "assistant");
        if (reasoningContent != null && !reasoningContent.isEmpty()) {
            msg.put("reasoning_content", reasoningContent);
        }

        List<Map<String, Object>> tcList = new ArrayList<>();
        for (ToolCall tc : toolCalls) {
            Map<String, Object> tcMap = new LinkedHashMap<>();
            tcMap.put("id", tc.id);
            tcMap.put("type", "function");
            Map<String, String> func = new LinkedHashMap<>();
            func.put("name", tc.name);
            func.put("arguments", tc.arguments);
            tcMap.put("function", func);
            tcList.add(tcMap);
        }
        msg.put("tool_calls", tcList);
        return msg;
    }

    private Map<String, Object> systemMessage() {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "system");
        String today = java.time.LocalDate.now().toString();
        msg.put("content", "今天是" + today + "。\n" + SYSTEM_PROMPT);
        return msg;
    }

    private Map<String, Object> userMessage(String content) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("content", content);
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
