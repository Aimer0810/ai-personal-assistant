package com.aiassistant.tool;

public record ToolResult(boolean success, String content, String displayText) {

    public static ToolResult ok(String content, String displayText) {
        return new ToolResult(true, content, displayText);
    }

    public static ToolResult fail(String content, String displayText) {
        return new ToolResult(false, content, displayText);
    }
}
