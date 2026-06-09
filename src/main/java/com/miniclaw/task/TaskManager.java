package com.miniclaw.task;

import com.miniclaw.MiniClaw;
import com.miniclaw.provider.LLMProvider;
import com.miniclaw.tool.ToolRegistry;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * 管理异步任务的生命周期。每个任务在独立线程中运行一个 MiniClaw agent loop。
 */
public class TaskManager implements AutoCloseable {

    private final ExecutorService executor;
    private final ConcurrentHashMap<String, Task> tasks = new ConcurrentHashMap<>();
    private final LLMProvider provider;
    private final ToolRegistry toolRegistry;

    public TaskManager(LLMProvider provider, ToolRegistry toolRegistry, int poolSize) {
        this.provider = provider;
        this.toolRegistry = toolRegistry;
        this.executor = Executors.newFixedThreadPool(poolSize, r -> {
            Thread t = new Thread(r, "miniclaw-task-" + System.nanoTime());
            t.setDaemon(true);
            return t;
        });
    }

    public TaskManager(LLMProvider provider, ToolRegistry toolRegistry) {
        this(provider, toolRegistry, 4);
    }

    /**
     * 提交一个异步任务，返回 Task 对象（立即返回，不阻塞）。
     */
    public Task submit(String prompt) {
        return submit(prompt, null);
    }

    public Task submit(String prompt, Consumer<String> onComplete) {
        String id = UUID.randomUUID().toString();
        Task task = new Task(id, prompt);
        tasks.put(id, task);

        Future<?> future = executor.submit(() -> {
            task.markRunning();
            try {
                MiniClaw agent = new MiniClaw(provider, toolRegistry);
                String result = agent.chat(prompt);
                task.markCompleted(result);
                if (onComplete != null) onComplete.accept(result);
            } catch (Exception e) {
                task.markFailed(e.getMessage());
            }
        });

        task.setFuture(future);
        return task;
    }

    /**
     * 阻塞直到任务完成，返回结果。
     */
    public String await(Task task, long timeoutMs) throws InterruptedException, TimeoutException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!task.status().isTerminal()) {
            if (System.currentTimeMillis() > deadline) throw new TimeoutException("Task timed out: " + task.id());
            Thread.sleep(100);
        }
        if (task.status() == TaskStatus.FAILED) throw new RuntimeException("Task failed: " + task.error());
        if (task.status() == TaskStatus.CANCELLED) throw new RuntimeException("Task cancelled");
        return task.result();
    }

    public Optional<Task> get(String id) {
        return Optional.ofNullable(tasks.get(id));
    }

    public List<Task> list() {
        return new ArrayList<>(tasks.values());
    }

    public List<Task> listByStatus(TaskStatus status) {
        return tasks.values().stream().filter(t -> t.status() == status).toList();
    }

    public boolean cancel(String id) {
        Task t = tasks.get(id);
        if (t == null || t.status().isTerminal()) return false;
        t.markCancelled();
        return true;
    }

    public void remove(String id) {
        tasks.remove(id);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
