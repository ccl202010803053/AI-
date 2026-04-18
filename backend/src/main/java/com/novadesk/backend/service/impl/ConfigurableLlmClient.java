package com.novadesk.backend.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.exception.BizException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

@Component
public class ConfigurableLlmClient implements LlmClient {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ConfigurableLlmClient(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public LlmResult streamChat(String model, String prompt, Consumer<String> chunkConsumer,
                                BooleanSupplier cancelled, Consumer<Runnable> cancelHookRegistrar) {
        try {
            if ("openai".equalsIgnoreCase(appProperties.getLlm().getProvider())) {
                return streamOpenAiCompatible(model, prompt, chunkConsumer, cancelled, cancelHookRegistrar);
            }
            return streamOllama(model, prompt, chunkConsumer, cancelled, cancelHookRegistrar);
        } catch (BizException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BizException("Model invocation failed, please confirm the local model service is available");
        }
    }

    private LlmResult streamOllama(String model, String prompt, Consumer<String> chunkConsumer,
                                   BooleanSupplier cancelled, Consumer<Runnable> cancelHookRegistrar) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("model", StringUtils.defaultIfBlank(model, appProperties.getLlm().getModel()));
        body.put("prompt", prompt);
        body.put("stream", true);
        body.put("options", Map.of("temperature", 0.4, "num_ctx", 4096));

        HttpURLConnection connection = createPostConnection(appProperties.getLlm().getBaseUrl() + "/api/generate", null);
        cancelHookRegistrar.accept(connection::disconnect);
        writeJsonBody(connection, body);

        StringBuilder full = new StringBuilder();
        int tokens = 0;

        try (InputStream inputStream = getResponseStream(connection);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while (!cancelled.getAsBoolean() && (line = reader.readLine()) != null) {
                String value = line.trim();
                if (value.isEmpty()) {
                    continue;
                }
                JsonNode node = objectMapper.readTree(value);
                String text = node.path("response").asText("");
                if (StringUtils.isNotBlank(text)) {
                    full.append(text);
                    chunkConsumer.accept(text);
                }
                if (node.path("done").asBoolean(false)) {
                    tokens = node.path("eval_count").asInt(0);
                }
            }
        } finally {
            connection.disconnect();
        }

        return new LlmResult(full.toString(), tokens);
    }

    private LlmResult streamOpenAiCompatible(String model, String prompt, Consumer<String> chunkConsumer,
                                             BooleanSupplier cancelled, Consumer<Runnable> cancelHookRegistrar) throws Exception {
        Map<String, Object> body = Map.of(
            "model", StringUtils.defaultIfBlank(model, appProperties.getLlm().getModel()),
            "stream", true,
            "messages", new Object[]{Map.of("role", "user", "content", prompt)}
        );

        String apiKey = StringUtils.defaultString(appProperties.getLlm().getApiKey());
        String chatPath = StringUtils.defaultIfBlank(appProperties.getLlm().getChatPath(), "/v1/chat/completions");
        HttpURLConnection connection = createPostConnection(appProperties.getLlm().getBaseUrl() + chatPath, apiKey);
        cancelHookRegistrar.accept(connection::disconnect);
        writeJsonBody(connection, body);

        StringBuilder full = new StringBuilder();

        try (InputStream inputStream = getResponseStream(connection);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while (!cancelled.getAsBoolean() && (line = reader.readLine()) != null) {
                String value = line.trim();
                if (!value.startsWith("data:")) {
                    continue;
                }
                String payload = value.substring(5).trim();
                if ("[DONE]".equals(payload)) {
                    continue;
                }
                JsonNode node = objectMapper.readTree(payload);
                String text = node.path("choices").path(0).path("delta").path("content").asText("");
                if (StringUtils.isNotBlank(text)) {
                    full.append(text);
                    chunkConsumer.accept(text);
                }
            }
        } finally {
            connection.disconnect();
        }

        return new LlmResult(full.toString(), Math.max(1, full.length() / 2));
    }

    private HttpURLConnection createPostConnection(String url, String apiKey) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(0);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "application/json");
        if (StringUtils.isNotBlank(apiKey)) {
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        }
        return connection;
    }

    private void writeJsonBody(HttpURLConnection connection, Object body) throws Exception {
        byte[] bytes = objectMapper.writeValueAsBytes(body);
        try (OutputStream outputStream = connection.getOutputStream()) {
            outputStream.write(bytes);
            outputStream.flush();
        }
    }

    private InputStream getResponseStream(HttpURLConnection connection) throws Exception {
        int status = connection.getResponseCode();
        if (status >= 200 && status < 300) {
            return connection.getInputStream();
        }
        InputStream errorStream = connection.getErrorStream();
        String message = "Model service responded with HTTP " + status;
        if (errorStream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(errorStream, StandardCharsets.UTF_8))) {
                String body = reader.lines().reduce("", (a, b) -> a + b);
                if (StringUtils.isNotBlank(body)) {
                    message = message + ": " + body;
                }
            }
        }
        throw new BizException(message);
    }
}
