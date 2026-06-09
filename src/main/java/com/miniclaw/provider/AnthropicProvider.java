package com.miniclaw.provider;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.miniclaw.tool.ToolDefinition;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

/**
 * Anthropic Messages API provider.
 * Handles the different message format (system is separate, tool_use blocks, etc.)
 */
public class AnthropicProvider implements LLMProvider {

    private static final String API_VERSION = "2023-06-01";

    private final ProviderConfig config;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public AnthropicProvider(ProviderConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
    }

    @Override
    public String getName() { return "anthropic"; }

    @Override
    public String getDefaultModel() { return config.defaultModel(); }

    @Override
    public LLMResponse complete(LLMRequest request) {
        try {
            ObjectNode body = buildRequestBody(request);
            String json = mapper.writeValueAsString(body);

            HttpRequest httpReq = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/v1/messages"))
                .header("Content-Type", "application/json")
                .header("x-api-key", config.apiKey())
                .header("anthropic-version", API_VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .timeout(Duration.ofSeconds(60))
                .build();

            HttpResponse<String> res = http.send(httpReq, HttpResponse.BodyHandlers.ofString());

            if (res.statusCode() != 200) {
                throw new RuntimeException("Anthropic API error " + res.statusCode() + ": " + res.body());
            }

            return parseResponse(res.body());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Anthropic request failed", e);
        }
    }

    private ObjectNode buildRequestBody(LLMRequest req) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", req.model());
        body.put("max_tokens", req.maxTokens());
        body.put("temperature", req.temperature());

        // Anthropic: system message is a top-level field
        ArrayNode messages = mapper.createArrayNode();
        for (Message m : req.messages()) {
            if (m.role() == Message.Role.system) {
                body.put("system", m.content());
                continue;
            }
            ObjectNode msg = mapper.createObjectNode();
            String role = m.role() == Message.Role.tool ? "user" : m.role().name();
            msg.put("role", role);

            if (m.hasToolCalls()) {
                // Assistant message with tool_use blocks
                ArrayNode content = mapper.createArrayNode();
                for (ToolCall tc : m.toolCalls()) {
                    ObjectNode block = mapper.createObjectNode();
                    block.put("type", "tool_use");
                    block.put("id", tc.id());
                    block.put("name", tc.toolName());
                    block.set("input", mapper.valueToTree(tc.arguments()));
                    content.add(block);
                }
                msg.set("content", content);
            } else if (m.role() == Message.Role.tool) {
                // Tool result — wrap in content block
                ArrayNode content = mapper.createArrayNode();
                ObjectNode block = mapper.createObjectNode();
                block.put("type", "tool_result");
                block.put("tool_use_id", m.toolCallId());
                block.put("content", m.content());
                content.add(block);
                msg.set("content", content);
            } else {
                msg.put("content", m.content() != null ? m.content() : "");
            }
            messages.add(msg);
        }
        body.set("messages", messages);

        if (!req.tools().isEmpty()) {
            ArrayNode tools = mapper.createArrayNode();
            for (ToolDefinition def : req.tools()) {
                ObjectNode tool = mapper.createObjectNode();
                tool.put("name", def.name());
                tool.put("description", def.description());
                ObjectNode schema = mapper.createObjectNode();
                schema.put("type", "object");
                ObjectNode props = mapper.createObjectNode();
                def.parameters().forEach((k, v) -> {
                    ObjectNode prop = mapper.createObjectNode();
                    prop.put("type", v.type());
                    prop.put("description", v.description());
                    if (v.enumValues() != null) {
                        ArrayNode en = mapper.createArrayNode();
                        for (String s : v.enumValues()) en.add(s);
                        prop.set("enum", en);
                    }
                    props.set(k, prop);
                });
                schema.set("properties", props);
                if (!def.required().isEmpty()) {
                    ArrayNode req2 = mapper.createArrayNode();
                    def.required().forEach(req2::add);
                    schema.set("required", req2);
                }
                tool.set("input_schema", schema);
                tools.add(tool);
            }
            body.set("tools", tools);
        }
        return body;
    }

    private LLMResponse parseResponse(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        JsonNode usage = root.path("usage");
        LLMResponse.Usage u = new LLMResponse.Usage(
            usage.path("input_tokens").asInt(),
            usage.path("output_tokens").asInt()
        );

        String stopReason = root.path("stop_reason").asText("end_turn");
        List<ToolCall> toolCalls = new ArrayList<>();
        StringBuilder textContent = new StringBuilder();

        for (JsonNode block : root.path("content")) {
            String type = block.path("type").asText();
            if ("text".equals(type)) {
                textContent.append(block.path("text").asText());
            } else if ("tool_use".equals(type)) {
                String id = block.path("id").asText();
                String name = block.path("name").asText();
                Map<String, Object> input = mapper.convertValue(
                    block.path("input"), new com.fasterxml.jackson.core.type.TypeReference<>() {});
                toolCalls.add(new ToolCall(id, name, input));
            }
        }

        if (!toolCalls.isEmpty()) {
            return LLMResponse.withToolCalls(toolCalls, u);
        }
        return LLMResponse.text(textContent.toString(), u);
    }
}
