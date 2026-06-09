package com.miniclaw.tool;

import java.util.*;

/**
 * 工具注册表：支持手动注册和 ServiceLoader 自动发现两种方式。
 */
public class ToolRegistry {

    private final Map<String, Tool> tools = new LinkedHashMap<>();

    public ToolRegistry register(Tool tool) {
        tools.put(tool.definition().name(), tool);
        return this;
    }

    /** 从 ServiceLoader 动态发现 classpath 中所有 Tool 实现 */
    public ToolRegistry discoverFromServiceLoader() {
        ServiceLoader<Tool> loader = ServiceLoader.load(Tool.class);
        for (Tool tool : loader) {
            register(tool);
            System.out.printf("[ToolRegistry] discovered: %s%n", tool.definition().name());
        }
        return this;
    }

    public Optional<Tool> find(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public ToolResult execute(String name, Map<String, Object> params) {
        return find(name)
            .map(t -> {
                try {
                    return t.execute(params);
                } catch (Exception e) {
                    return ToolResult.fail("Tool execution failed: " + e.getMessage());
                }
            })
            .orElse(ToolResult.fail("Unknown tool: " + name));
    }

    public List<ToolDefinition> definitions() {
        return tools.values().stream().map(Tool::definition).toList();
    }

    public Set<String> toolNames() {
        return Collections.unmodifiableSet(tools.keySet());
    }

    public int size() { return tools.size(); }
}
