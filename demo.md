# MiniClaw Demo Script

## 第零步 — 启动

```bash
docker run -it --rm \
  -e OLLAMA_BASE_URL=http://host.docker.internal:11434 \
  -e OLLAMA_MODEL=qwen2.5:7b \
  miniclaw:chat
```

---

## 第一步 — 建立记忆

```
我叫明哲
```

---

## 第二步 — 切换模型

```
/model
```
```
/model ollama qwen2.5:14b
```
```
/model
```

---

## 第三步 — 验证记忆保留

```
我叫什么名字
```

---

## 第四步 — 动态工具发现

```
/tools
```
```
/plugin com.miniclaw.tool.builtin.WeatherTool
```
```
/tools
```

---

## 第五步 — 任务管理系统

```
/task calculate 999 * 888
```
```
/task what time is it in Tokyo right now?
```
```
/tasks
```
```
/tasks
```
