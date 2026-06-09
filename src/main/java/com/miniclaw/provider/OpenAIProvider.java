package com.miniclaw.provider;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.miniclaw.tool.ToolDefinition;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

/**
 * OpenAI-compatible provider (works with OpenAI, Azure OpenAI, any OpenAI-compat endpoint).
 */
public class OpenAIProvider implements LLMProvider {

    private final ProviderConfig config;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenAIProvider(ProviderConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
    }

    @Override
    public String getName() { return "openai"; }

    @Override
    public String getDefaultModel() { return config.defaultModel(); }

    @Override
    public LLMResponse complete(LLMRequest request) {
        try {
            ObjectNode body = buildRequestBody(request);
            String json = mapper.writeValueAsString(body);

            HttpRequest httpReq = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .timeout(Duration.ofSeconds(60))
                .build();

            HttpResponse<String> res = http.send(httpReq, HttpResponse.BodyHandlers.ofString());

            if (res.statusCode() != 200) {
                throw new RuntimeException("OpenAI API error " + res.statusCode() + ": " + res.body());
            }

            return parseResponse(res.body());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("OpenAI request failed", e);
        }
    }

    private ObjectNode buildRequestBody(LLMRequest req) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", req.model());
        body.put("temperature", req.temperature());
        body.put("max_tokens", req.maxTokens());

        ArrayNode messages = mapper.createArrayNode();
        for (Message m : req.messages()) {
            ObjectNode msg = mapper.createObjectNode();
            msg.put("role", m.role().name());

            if (m.hasToolCalls()) {
                // Assistant message that called tools — include tool_calls array, content=null
                msg.putNull("content");
                ArrayNode tcs = mapper.createArrayNode();
                for (ToolCall tc : m.toolCalls()) {
                    ObjectNode tcNode = mapper.createObjectNode();
                    tcNode.put("id", tc.id());
                    tcNode.put("type", "function");
                    ObjectNode fn = mapper.createObjectNode();
                    fn.put("name", tc.toolName());
                    // OpenAI expects arguments as a JSON-encoded string
                    fn.put("arguments", mapper.<JsonNode>valueToTree(tc.arguments()).toString());
                    tcNode.set("function", fn);
                    tcs.add(tcNode);
                }
                msg.set("tool_calls", tcs);
            } else {
                msg.put("content", m.content() != null ? m.content() : "");
            }

            if (m.toolCallId() != null) msg.put("tool_call_id", m.toolCallId());
            if (m.name() != null) msg.put("name", m.name());
            messages.add(msg);
        }
        body.set("messages", messages);

        if (!req.tools().isEmpty()) {
            ArrayNode tools = mapper.createArrayNode();
            for (ToolDefinition def : req.tools()) {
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
                    if (v.enumValues() != null) {
                        ArrayNode en = mapper.createArrayNode();
                        for (String s : v.enumValues()) en.add(s);
                        prop.set("enum", en);
                    }
                    props.set(k, prop);
                });
                params.set("properties", props);
                if (!def.required().isEmpty()) {
                    ArrayNode req2 = mapper.createArrayNode();
                    def.required().forEach(req2::add);
                    params.set("required", req2);
                }
                func.set("parameters", params);
                tool.set("function", func);
                tools.add(tool);
            }
            body.set("tools", tools);
        }
        return body;
    }

    private LLMResponse parseResponse(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        JsonNode choice = root.path("choices").get(0);
        JsonNode msg = choice.path("message");
        String finishReason = choice.path("finish_reason").asText("stop");

        JsonNode usage = root.path("usage");
        LLMResponse.Usage u = new LLMResponse.Usage(
            usage.path("prompt_tokens").asInt(),
            usage.path("completion_tokens").asInt()
        );

        if (msg.has("tool_calls") && !msg.path("tool_calls").isEmpty()) {
            List<ToolCall> calls = new ArrayList<>();
            for (JsonNode tc : msg.path("tool_calls")) {
                String id = tc.path("id").asText();
                String name = tc.path("function").path("name").asText();
                String argsJson = tc.path("function").path("arguments").asText();
                Map<String, Object> args = mapper.readValue(argsJson, new com.fasterxml.jackson.core.type.TypeReference<>() {});
                calls.add(new ToolCall(id, name, args));
            }
            return LLMResponse.withToolCalls(calls, u);
        }

        String content = msg.path("content").asText("");
        return LLMResponse.text(content, u);
    }
}
