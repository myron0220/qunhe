package com.miniclaw.tool;

import java.util.Map;

/**
 * 所有工具实现此接口。通过 ServiceLoader 或手动注册。
 */
public interface Tool {
    ToolDefinition definition();
    ToolResult execute(Map<String, Object> params);
}
