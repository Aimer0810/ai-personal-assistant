package com.aiassistant.service;

import com.aiassistant.entity.ChatMessageEntity;
import com.aiassistant.entity.ChatSessionEntity;
import com.aiassistant.repository.ChatMessageRepository;
import com.aiassistant.repository.ChatSessionRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class SessionService {
    private static final Logger log = LoggerFactory.getLogger(SessionService.class);

    private final ChatSessionRepository sessions;
    private final ChatMessageRepository messages;
    private final ObjectMapper mapper;

    public SessionService(ChatSessionRepository sessions, ChatMessageRepository messages, ObjectMapper mapper) {
        this.sessions = sessions;
        this.messages = messages;
        this.mapper = mapper;
    }

    /** 加载会话历史（同时校验所有权）。会话不存在返回空列表 */
    public List<Map<String, Object>> getHistory(String sessionId, Long userId) {
        Optional<ChatSessionEntity> s = sessions.findByIdAndUserId(sessionId, userId);
        if (s.isEmpty()) return new ArrayList<>();
        List<ChatMessageEntity> list = messages.findBySessionIdOrderBySeqAsc(sessionId);
        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (ChatMessageEntity m : list) {
            try {
                result.add(mapper.readValue(m.getPayload(), new TypeReference<Map<String, Object>>() {}));
            } catch (Exception e) {
                log.warn("解析消息失败 id={}: {}", m.getId(), e.getMessage());
            }
        }
        return result;
    }

    /** 全量替换会话消息。若会话不存在则创建（标题取第一条用户消息） */
    @Transactional
    public void saveHistory(String sessionId, Long userId, List<Map<String, Object>> allMessages) {
        ChatSessionEntity s = sessions.findByIdAndUserId(sessionId, userId).orElse(null);
        if (s == null) {
            s = new ChatSessionEntity();
            s.setId(sessionId);
            s.setUserId(userId);
            s.setTitle(deriveTitle(allMessages));
            s.setCreatedAt(LocalDateTime.now());
        }
        s.setUpdatedAt(LocalDateTime.now());
        if (s.getTitle() == null || s.getTitle().isBlank()) {
            s.setTitle(deriveTitle(allMessages));
        }
        sessions.save(s);

        messages.deleteBySessionId(sessionId);
        int seq = 0;
        List<ChatMessageEntity> toSave = new ArrayList<>(allMessages.size());
        for (Map<String, Object> m : allMessages) {
            ChatMessageEntity e = new ChatMessageEntity();
            e.setSessionId(sessionId);
            e.setSeq(seq++);
            try {
                e.setPayload(mapper.writeValueAsString(m));
            } catch (Exception ex) {
                e.setPayload("{}");
            }
            toSave.add(e);
        }
        messages.saveAll(toSave);
    }

    public List<Map<String, Object>> listSessions(Long userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ChatSessionEntity s : sessions.findByUserIdOrderByUpdatedAtDesc(userId)) {
            result.add(Map.of(
                    "id", s.getId(),
                    "title", s.getTitle() == null ? "新对话" : s.getTitle(),
                    "updatedAt", s.getUpdatedAt().toString()
            ));
        }
        return result;
    }

    @Transactional
    public void renameSession(String sessionId, Long userId, String newTitle) {
        sessions.findByIdAndUserId(sessionId, userId).ifPresent(s -> {
            s.setTitle(newTitle);
            sessions.save(s);
        });
    }

    @Transactional
    public void clearHistory(String sessionId, Long userId) {
        sessions.findByIdAndUserId(sessionId, userId).ifPresent(s -> {
            messages.deleteBySessionId(sessionId);
            sessions.delete(s);
        });
    }

    private String deriveTitle(List<Map<String, Object>> msgs) {
        for (Map<String, Object> m : msgs) {
            if ("user".equals(m.get("role"))) {
                Object c = m.get("content");
                if (c instanceof String s && !s.isBlank()) {
                    return s.length() > 20 ? s.substring(0, 20) + "..." : s;
                }
            }
        }
        return "新对话";
    }
}
