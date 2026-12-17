package com.aiassistant.tool;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ToolRegistry {
    private final Map<String, Tool> tools;

    public ToolRegistry(List<Tool> toolList) {
        this.tools = new LinkedHashMap<>();
        for (Tool tool : toolList) {
            tools.put(tool.name(), tool);
        }
    }

    public List<Tool> getAll() {
        return new ArrayList<>(tools.values());
    }

    public Tool get(String name) {
        Tool tool = tools.get(name);
        if (tool == null) {
            throw new IllegalArgumentException("未知工具: " + name);
        }
        return tool;
    }

    public List<Map<String, Object>> toOpenAiTools() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Tool tool : tools.values()) {
            Map<String, Object> function = new LinkedHashMap<>();
            function.put("name", tool.name());
            function.put("description", tool.description());
            function.put("parameters", tool.parameters());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "function");
            item.put("function", function);
            result.add(item);
        }
        return result;
    }
}
