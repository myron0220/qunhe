package com.miniclaw.task;

import java.time.Instant;
import java.util.concurrent.Future;

public class Task {

    private final String id;
    private final String prompt;
    private volatile TaskStatus status;
    private volatile String result;
    private volatile String error;
    private final Instant createdAt;
    private volatile Instant startedAt;
    private volatile Instant completedAt;
    private Future<?> future;

    public Task(String id, String prompt) {
        this.id = id;
        this.prompt = prompt;
        this.status = TaskStatus.PENDING;
        this.createdAt = Instant.now();
    }

    // --- package-private state transitions ---

    void markRunning() {
        this.status = TaskStatus.RUNNING;
        this.startedAt = Instant.now();
    }

    void markCompleted(String result) {
        this.result = result;
        this.status = TaskStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    void markFailed(String error) {
        this.error = error;
        this.status = TaskStatus.FAILED;
        this.completedAt = Instant.now();
    }

    void markCancelled() {
        this.status = TaskStatus.CANCELLED;
        this.completedAt = Instant.now();
        if (future != null) future.cancel(true);
    }

    void setFuture(Future<?> future) { this.future = future; }

    // --- public accessors ---

    public String id() { return id; }
    public String prompt() { return prompt; }
    public TaskStatus status() { return status; }
    public String result() { return result; }
    public String error() { return error; }
    public Instant createdAt() { return createdAt; }
    public Instant startedAt() { return startedAt; }
    public Instant completedAt() { return completedAt; }

    public long durationMs() {
        if (startedAt == null || completedAt == null) return -1;
        return completedAt.toEpochMilli() - startedAt.toEpochMilli();
    }

    @Override
    public String toString() {
        return "Task[%s status=%s prompt='%s']".formatted(
            id.substring(0, 8), status, prompt.length() > 50 ? prompt.substring(0, 50) + "..." : prompt
        );
    }
}
