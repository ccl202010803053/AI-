package com.novadesk.backend.service.impl;

import java.util.function.Consumer;
import java.util.function.BooleanSupplier;

public interface LlmClient {

    LlmResult streamChat(String model, String prompt, Consumer<String> chunkConsumer, BooleanSupplier cancelled, Consumer<Runnable> cancelHookRegistrar);

    record LlmResult(String content, Integer tokens) {
    }
}
