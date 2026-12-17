package com.aiassistant.service;

import com.aiassistant.agent.ReActLoop;
import com.aiassistant.dto.ChatResponse;
import com.aiassistant.dto.SseEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.*;

@Service
public class ChatService {
    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ReActLoop reActLoop;
    private final SessionService sessionService;

    public ChatService(ReActLoop reActLoop, SessionService sessionService) {
        this.reActLoop = reActLoop;
        this.sessionService = sessionService;
    }

    public Flux<SseEvent> streamChat(String sessionId, Long userId, String userMessage) {
        List<Map<String, Object>> history = sessionService.getHistory(sessionId, userId);

        StringBuilder assistantContent = new StringBuilder();

        return reActLoop.execute(history, userMessage, userId)
                .doOnNext(event -> {
                    if ("message".equals(event.getType()) && event.getData() != null) {
                        String content = extractContent(event);
                        if (content != null) {
                            assistantContent.append(content);
                        }
                    }
                })
                .doOnComplete(() -> {
                    history.add(Map.of("role", "user", "content", userMessage));
                    history.add(Map.of("role", "assistant", "content", assistantContent.toString()));
                    sessionService.saveHistory(sessionId, userId, history);
                });
    }

    public ChatResponse chat(String sessionId, Long userId, String userMessage) {
        List<Map<String, Object>> history = sessionService.getHistory(sessionId, userId);

        StringBuilder content = new StringBuilder();
        try {
            reActLoop.execute(history, userMessage, userId)
                    .doOnNext(event -> {
                        if ("message".equals(event.getType()) && event.getData() != null) {
                            String text = extractContent(event);
                            if (text != null) {
                                content.append(text);
                            }
                        }
                    })
                    .blockLast();
        } catch (Exception e) {
            log.error("ChatService error: {}", e.getMessage(), e);
            throw new RuntimeException("对话失败: " + e.getMessage(), e);
        }

        history.add(Map.of("role", "user", "content", userMessage));
        history.add(Map.of("role", "assistant", "content", content.toString()));
        sessionService.saveHistory(sessionId, userId, history);

        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setContent(content.toString());
        return response;
    }

    public void clearHistory(String sessionId, Long userId) {
        sessionService.clearHistory(sessionId, userId);
    }

    /**
     * 直接从 SseEvent 的 data 对象提取 content 字符串，
     * 避免 JSON 序列化/反序列化往返。
     */
    private String extractContent(SseEvent event) {
        Object data = event.getData();
        // SseEvent 内部 record 是 private，但序列化后前端可识别；
        // 此处用反射读取 content 字段，保持类型安全
        try {
            var clazz = data.getClass();
            var method = clazz.getMethod("content");
            Object val = method.invoke(data);
            return val instanceof String s ? s : null;
        } catch (Exception e) {
            return null;
        }
    }
}
