package com.aiassistant.tool;

import java.util.Map;

public interface Tool {
    String name();
    String description();
    Map<String, Object> parameters();
    ToolResult execute(Map<String, Object> args);
}
