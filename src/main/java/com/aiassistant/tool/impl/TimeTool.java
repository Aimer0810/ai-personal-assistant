package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TimeTool implements Tool {

    @Override
    public String name() { return "get_current_time"; }

    @Override
    public String description() { return "获取当前日期和时间"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "timezone", Map.of("type", "string", "description", "时区，例如：Asia/Shanghai、America/New_York，默认为 Asia/Shanghai")
        ));
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String timezone = (String) args.getOrDefault("timezone", "Asia/Shanghai");
        ZonedDateTime now = ZonedDateTime.now(java.time.ZoneId.of(timezone));
        String text = "当前时间：" + now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
        return ToolResult.ok(text, text);
    }
}
