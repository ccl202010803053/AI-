package com.novadesk.backend.service.impl;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

@Component
public class GenerationTaskRegistry {

    private final Map<Long, GenerationTaskHandle> conversationTasks = new ConcurrentHashMap<>();

    public GenerationTaskHandle register(Long conversationId, Long messageId) {
        GenerationTaskHandle handle = new GenerationTaskHandle(conversationId, messageId);
        GenerationTaskHandle previous = conversationTasks.put(conversationId, handle);
        if (previous != null) {
            previous.cancel();
        }
        return handle;
    }

    public GenerationTaskHandle get(Long conversationId) {
        return conversationTasks.get(conversationId);
    }

    public void clear(Long conversationId, Long taskId) {
        conversationTasks.computeIfPresent(conversationId, (key, current) ->
            current.getTaskId().equals(taskId) ? null : current
        );
    }

    public static class GenerationTaskHandle implements BooleanSupplier {

        private final Long conversationId;
        private final Long taskId;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private final List<Runnable> cleanupHooks = new CopyOnWriteArrayList<>();
        private volatile Future<?> future;

        public GenerationTaskHandle(Long conversationId, Long taskId) {
            this.conversationId = conversationId;
            this.taskId = taskId;
        }

        public Long getConversationId() {
            return conversationId;
        }

        public Long getTaskId() {
            return taskId;
        }

        public boolean isCancelled() {
            return cancelled.get();
        }

        @Override
        public boolean getAsBoolean() {
            return isCancelled();
        }

        public void setFuture(Future<?> future) {
            this.future = future;
        }

        public void onCancel(Runnable cleanupHook) {
            cleanupHooks.add(cleanupHook);
            if (cancelled.get()) {
                cleanupHook.run();
            }
        }

        public void cancel() {
            if (!cancelled.compareAndSet(false, true)) {
                return;
            }
            cleanupHooks.forEach(Runnable::run);
            if (future != null) {
                future.cancel(true);
            }
        }
    }
}
