package com.miniclaw.tool;

public record ToolResult(boolean success, Object data, String error) {

    public static ToolResult ok(Object data) {
        return new ToolResult(true, data, null);
    }

    public static ToolResult fail(String error) {
        return new ToolResult(false, null, error);
    }

    public String toContent() {
        if (success) {
            return data instanceof String s ? s : data.toString();
        }
        return "Error: " + error;
    }
}
