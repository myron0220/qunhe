package com.miniclaw.provider;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public record ToolCall(
    @JsonProperty("id") String id,
    @JsonProperty("tool_name") String toolName,
    @JsonProperty("arguments") Map<String, Object> arguments
) {}
