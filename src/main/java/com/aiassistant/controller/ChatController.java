package com.aiassistant.controller;

import com.aiassistant.dto.ChatRequest;
import com.aiassistant.dto.ChatResponse;
import com.aiassistant.dto.SseEvent;
import com.aiassistant.security.CurrentUser;
import com.aiassistant.service.ChatService;
import com.aiassistant.service.SessionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ChatController {
    private final ChatService chatService;
    private final SessionService sessionService;
    private final ObjectMapper mapper;
    private final CurrentUser currentUser;

    public ChatController(ChatService chatService, SessionService sessionService,
                          ObjectMapper mapper, CurrentUser currentUser) {
        this.chatService = chatService;
        this.sessionService = sessionService;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();
        return chatService.chat(sessionId, currentUser.requireId(), request.getMessage());
    }

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(
            @RequestParam String sessionId,
            @RequestParam String message) {

        Long userId = currentUser.requireId();
        SseEmitter emitter = new SseEmitter(300_000L);

        chatService.streamChat(sessionId, userId, message)
                .subscribe(
                        event -> {
                            try {
                                String data = event.getData() != null
                                        ? mapper.writeValueAsString(event.getData())
                                        : "";
                                emitter.send(SseEmitter.event()
                                        .name(event.getType())
                                        .data(data));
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

    @GetMapping("/sessions")
    public List<Map<String, Object>> listSessions() {
        return sessionService.listSessions(currentUser.requireId());
    }

    @PutMapping("/chat/{sessionId}/rename")
    public void renameSession(@PathVariable String sessionId, @RequestBody Map<String, String> body) {
        String newTitle = body.get("title");
        if (newTitle != null && !newTitle.isBlank()) {
            sessionService.renameSession(sessionId, currentUser.requireId(), newTitle);
        }
    }

    @GetMapping("/chat/{sessionId}/history")
    public List<Map<String, Object>> getHistory(@PathVariable String sessionId) {
        return sessionService.getHistory(sessionId, currentUser.requireId());
    }

    @DeleteMapping("/chat/{sessionId}")
    public void clearHistory(@PathVariable String sessionId) {
        chatService.clearHistory(sessionId, currentUser.requireId());
    }
}
