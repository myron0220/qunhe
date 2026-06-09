package com.miniclaw.provider;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

/**
 * Ollama provider using /api/chat (OpenAI-compatible format).
 * Tool calling support requires Ollama >= 0.3 with a model that supports it (e.g. llama3.1).
 */
public class OllamaProvider implements LLMProvider {

    private final ProviderConfig config;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public OllamaProvider(ProviderConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    }

    @Override
    public String getName() { return "ollama"; }

    @Override
    public String getDefaultModel() { return config.defaultModel(); }

    @Override
    public LLMResponse complete(LLMRequest request) {
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("model", request.model());
            body.put("stream", false);

            ObjectNode options = mapper.createObjectNode();
            options.put("temperature", request.temperature());
            options.put("num_predict", request.maxTokens());
            body.set("options", options);

            ArrayNode messages = mapper.createArrayNode();
            for (Message m : request.messages()) {
                ObjectNode msg = mapper.createObjectNode();
                String role = m.role() == Message.Role.tool ? "tool" : m.role().name();
                msg.put("role", role);
                msg.put("content", m.content() != null ? m.content() : "");
                if (m.toolCallId() != null) msg.put("tool_call_id", m.toolCallId());
                messages.add(msg);
            }
            body.set("messages", messages);

            // Ollama tool format mirrors OpenAI
            if (!request.tools().isEmpty()) {
                ArrayNode tools = mapper.createArrayNode();
                for (var def : request.tools()) {
                    ObjectNode tool = mapper.createObjectNode();
                    tool.put("type", "function");
                    ObjectNode func = mapper.createObjectNode();
                    func.put("name", def.name());
                    func.put("description", def.description());
                    ObjectNode params = mapper.createObjectNode();
                    params.put("type", "object");
                    ObjectNode props = mapper.createObjectNode();
                    def.parameters().forEach((k, v) -> {
                        ObjectNode prop = mapper.createObjectNode();
                        prop.put("type", v.type());
                        prop.put("description", v.description());
                        props.set(k, prop);
                    });
                    params.set("properties", props);
                    func.set("parameters", params);
                    tool.set("function", func);
                    tools.add(tool);
                }
                body.set("tools", tools);
            }

            String json = mapper.writeValueAsString(body);
            HttpRequest httpReq = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/chat"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .timeout(Duration.ofSeconds(120))
                .build();

            HttpResponse<String> res = http.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new RuntimeException("Ollama error " + res.statusCode() + ": " + res.body());
            }
            return parseResponse(res.body());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Ollama request failed", e);
        }
    }

    private LLMResponse parseResponse(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        JsonNode msg = root.path("message");
        LLMResponse.Usage u = new LLMResponse.Usage(
            root.path("prompt_eval_count").asInt(),
            root.path("eval_count").asInt()
        );

        if (msg.has("tool_calls") && !msg.path("tool_calls").isEmpty()) {
            List<ToolCall> calls = new ArrayList<>();
            for (JsonNode tc : msg.path("tool_calls")) {
                String name = tc.path("function").path("name").asText();
                JsonNode argsNode = tc.path("function").path("arguments");
                Map<String, Object> args = mapper.convertValue(argsNode, new com.fasterxml.jackson.core.type.TypeReference<>() {});
                calls.add(new ToolCall(UUID.randomUUID().toString(), name, args));
            }
            return LLMResponse.withToolCalls(calls, u);
        }

        String content = msg.path("content").asText("");
        return LLMResponse.text(content, u);
    }
}
