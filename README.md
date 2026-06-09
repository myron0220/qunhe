# MiniClaw

A minimal Java AI assistant framework with pluggable LLM providers, a tool system, and async task management.

## Architecture

```
MiniClaw (agent loop)
├── provider/   — Unified LLM interface: OpenAI · Anthropic · Ollama
├── tool/       — Plugin tool system with ServiceLoader auto-discovery
└── task/       — Async task management with thread pool
```

## Quick Start

### Requirements

- Docker (no local Java needed), **or** Java 21 + Maven 3.9+

### Run with Docker

```bash
# 1. Build
docker build -t miniclaw:chat .

# 2. Run (interactive chat)
docker run -it --rm \
  -e MINICLAW_PROVIDER=ollama \
  -e OLLAMA_BASE_URL=http://host.docker.internal:11434 \
  -e OLLAMA_MODEL=qwen2.5:7b \
  miniclaw:chat
```

### Run with Maven

```bash
mvn package -q
MINICLAW_PROVIDER=ollama java -jar target/miniclaw-1.0-SNAPSHOT.jar
```

## Configuration

All configuration is via environment variables.

### Provider selection

| Variable | Default | Description |
|----------|---------|-------------|
| `MINICLAW_PROVIDER` | `ollama` | Which LLM to use: `ollama` · `openai` · `anthropic` |

### Ollama

| Variable | Default | Description |
|----------|---------|-------------|
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama server URL |
| `OLLAMA_MODEL` | `llama3.2` | Model name (must support tool calling, e.g. `qwen2.5:7b`) |

```bash
# Pull a model first
ollama pull qwen2.5:7b

# Run
MINICLAW_PROVIDER=ollama \
OLLAMA_MODEL=qwen2.5:7b \
java -jar target/miniclaw-1.0-SNAPSHOT.jar
```

### OpenAI

| Variable | Default | Description |
|----------|---------|-------------|
| `OPENAI_API_KEY` | *(required)* | API key |
| `OPENAI_BASE_URL` | `https://api.openai.com/v1` | Base URL (compatible with any OpenAI-format endpoint) |
| `OPENAI_MODEL` | `gpt-4o-mini` | Model name |

```bash
MINICLAW_PROVIDER=openai \
OPENAI_API_KEY=sk-... \
java -jar target/miniclaw-1.0-SNAPSHOT.jar
```

### Anthropic

| Variable | Default | Description |
|----------|---------|-------------|
| `ANTHROPIC_API_KEY` | *(required)* | API key |
| `ANTHROPIC_MODEL` | `claude-haiku-4-5-20251001` | Model name |

```bash
MINICLAW_PROVIDER=anthropic \
ANTHROPIC_API_KEY=sk-ant-... \
java -jar target/miniclaw-1.0-SNAPSHOT.jar
```

## Chat Commands

| Command | Effect |
|---------|--------|
| `/tools` | List available tools |
| `/reset` | Clear conversation history |
| `/quit` | Exit |

## Built-in Tools

| Tool | Description |
|------|-------------|
| `calculator` | Evaluates arithmetic expressions: `+` `-` `*` `/` and parentheses |
| `get_current_time` | Returns current date/time for any IANA timezone |
| `web_search` | Searches DuckDuckGo Instant Answers (no API key required) |

## Adding Custom Tools

Implement the `Tool` interface and register it — either via `ServiceLoader` or manually.

```java
public class MyTool implements Tool {

    private static final ToolDefinition DEF = ToolDefinition.builder("my_tool")
        .description("Does something useful")
        .param("input", ToolParameter.string("The input value"), true)
        .build();

    @Override
    public ToolDefinition definition() { return DEF; }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String input = String.valueOf(params.get("input"));
        return ToolResult.ok("Result: " + input);
    }
}
```

**Option A — ServiceLoader (auto-discovery):**
Add the class name to `src/main/resources/META-INF/services/com.miniclaw.tool.Tool`.

**Option B — Manual registration:**
```java
ToolRegistry registry = new ToolRegistry()
    .discoverFromServiceLoader()
    .register(new MyTool());
```

## Programmatic Usage

```java
// Single-turn chat
LLMProvider provider = ProviderFactory.openAI("sk-...");
ToolRegistry  tools   = new ToolRegistry().discoverFromServiceLoader();
MiniClaw      agent   = new MiniClaw(provider, tools);

String answer = agent.chat("What is 42 * 1337?");

// Multi-turn conversation (history is maintained automatically)
agent.chat("My name is Alice.");
agent.chat("What's my name?");   // → "Alice"
agent.reset();                   // clear history

// Async task management
try (TaskManager tm = new TaskManager(provider, tools)) {
    Task t = tm.submit("Summarize the weather in Tokyo");
    String result = tm.await(t, 30_000); // timeout ms
}
```
