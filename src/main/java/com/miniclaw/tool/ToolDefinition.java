package com.miniclaw.tool;

import java.util.List;
import java.util.Map;

public record ToolDefinition(
    String name,
    String description,
    Map<String, ToolParameter> parameters,
    List<String> required
) {
    public static Builder builder(String name) {
        return new Builder(name);
    }

    public static class Builder {
        private final String name;
        private String description = "";
        private final java.util.LinkedHashMap<String, ToolParameter> parameters = new java.util.LinkedHashMap<>();
        private final java.util.ArrayList<String> required = new java.util.ArrayList<>();

        Builder(String name) { this.name = name; }

        public Builder description(String d) { this.description = d; return this; }

        public Builder param(String name, ToolParameter p, boolean isRequired) {
            parameters.put(name, p);
            if (isRequired) required.add(name);
            return this;
        }

        public Builder param(String name, ToolParameter p) {
            return param(name, p, false);
        }

        public ToolDefinition build() {
            return new ToolDefinition(name, description, Map.copyOf(parameters), List.copyOf(required));
        }
    }
}
