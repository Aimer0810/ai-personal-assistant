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
