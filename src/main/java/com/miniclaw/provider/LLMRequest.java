package com.miniclaw.provider;

import com.miniclaw.tool.ToolDefinition;
import java.util.List;

public class LLMRequest {
    private final String model;
    private final List<Message> messages;
    private final List<ToolDefinition> tools;
    private final double temperature;
    private final int maxTokens;

    private LLMRequest(Builder b) {
        this.model = b.model;
        this.messages = List.copyOf(b.messages);
        this.tools = b.tools == null ? List.of() : List.copyOf(b.tools);
        this.temperature = b.temperature;
        this.maxTokens = b.maxTokens;
    }

    public String model() { return model; }
    public List<Message> messages() { return messages; }
    public List<ToolDefinition> tools() { return tools; }
    public double temperature() { return temperature; }
    public int maxTokens() { return maxTokens; }

    public static Builder builder(String model) { return new Builder(model); }

    public static class Builder {
        private final String model;
        private List<Message> messages = List.of();
        private List<ToolDefinition> tools;
        private double temperature = 0.7;
        private int maxTokens = 2048;

        Builder(String model) { this.model = model; }

        public Builder messages(List<Message> messages) { this.messages = messages; return this; }
        public Builder tools(List<ToolDefinition> tools) { this.tools = tools; return this; }
        public Builder temperature(double t) { this.temperature = t; return this; }
        public Builder maxTokens(int n) { this.maxTokens = n; return this; }
        public LLMRequest build() { return new LLMRequest(this); }
    }
}
