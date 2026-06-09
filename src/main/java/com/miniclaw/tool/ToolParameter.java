package com.miniclaw.tool;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ToolParameter(
    @JsonProperty("type") String type,
    @JsonProperty("description") String description,
    @JsonProperty("enum") String[] enumValues
) {
    public static ToolParameter string(String description) {
        return new ToolParameter("string", description, null);
    }

    public static ToolParameter number(String description) {
        return new ToolParameter("number", description, null);
    }

    public static ToolParameter bool(String description) {
        return new ToolParameter("boolean", description, null);
    }

    public static ToolParameter enumOf(String description, String... values) {
        return new ToolParameter("string", description, values);
    }
}
