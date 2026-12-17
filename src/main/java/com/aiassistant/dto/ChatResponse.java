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
