package com.aiassistant.tool.impl;

import com.aiassistant.tool.Tool;
import com.aiassistant.tool.ToolResult;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CalculatorTool implements Tool {

    @Override
    public String name() { return "calculator"; }

    @Override
    public String description() { return "计算数学表达式，支持加减乘除、乘方、括号、sqrt/abs/sin/cos/log等函数"; }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of(
            "expression", Map.of("type", "string", "description", "数学表达式，例如：2 + 3 * 4")
        ));
        schema.put("required", List.of("expression"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> args) {
        String expression = (String) args.get("expression");
        if (expression == null || expression.isBlank()) {
            return ToolResult.fail("表达式不能为空", "请输入一个数学表达式");
        }
        try {
            Expression exp = new ExpressionBuilder(expression).build();
            double result = exp.evaluate();
            String text = expression + " = " + formatResult(result);
            return ToolResult.ok(text, text);
        } catch (Exception e) {
            return ToolResult.fail("计算失败: " + e.getMessage(), expression + " 计算出错");
        }
    }

    private String formatResult(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
