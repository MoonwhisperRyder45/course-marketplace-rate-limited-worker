package dev.learningmarket.infrai;

import dev.learningmarket.config.WorkerConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class InfraiQueueClient {
    private final HttpClient http;
    private final WorkerConfig config;

    public InfraiQueueClient(WorkerConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(config.requestTimeout()).build();
    }

    public List<Map<String, Object>> consume() {
        Map<String, Object> data = post("/v1/queue/consume", Map.of(
                "queue", config.queue(),
                "max_messages", config.maxMessages(),
                "visibility_timeout", config.visibilityTimeout()), null);
        Object messages = data.get("messages");
        if (!(messages instanceof List<?> list)) return List.of();
        return list.stream().map(this::object).toList();
    }

    public void ack(String messageId) {
        post("/v1/queue/ack", Map.of("queue", config.queue(), "message_id", messageId), null);
    }

    public void publish(Map<String, Object> payload, String operationId) {
        post("/v1/queue/publish", Map.of("queue", config.queue(), "payload", payload), operationId);
    }

    private Map<String, Object> post(String path, Map<String, Object> body, String operationId) {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(config.baseUri().resolve(path))
                    .timeout(config.requestTimeout())
                    .header("Authorization", "Bearer " + config.apiKey())
                    .header("Content-Type", "application/json")
                    .method("POST", HttpRequest.BodyPublishers.ofString(Json.write(body)));
            if (operationId != null) builder.header("Idempotency-Key", operationId);
            HttpResponse<String> response = send(builder.build());
            Map<String, Object> envelope = object(Json.parse(response.body()));
            if (response.statusCode() == 429 && attempt < 3) {
                pause(response, attempt);
                continue;
            }
            if (!Boolean.TRUE.equals(envelope.get("ok"))) {
                throw new InfraiException(response.statusCode(), object(envelope.get("error")));
            }
            if (response.statusCode() >= 500) {
                throw new IllegalStateException("Infrai transport status " + response.statusCode());
            }
            return object(envelope.get("data"));
        }
        throw new IllegalStateException("Retry budget exhausted");
    }

    private HttpResponse<String> send(HttpRequest request) {
        try { return http.send(request, HttpResponse.BodyHandlers.ofString()); }
        catch (IOException e) { throw new IllegalStateException("Queue transport failed", e); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Interrupted", e); }
    }

    private void pause(HttpResponse<?> response, int attempt) {
        long seconds = response.headers().firstValue("Retry-After")
                .map(this::retrySeconds).orElse(1L << attempt);
        try { Thread.sleep(Duration.ofSeconds(seconds).toMillis()); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Interrupted", e); }
    }

    private long retrySeconds(String value) {
        try { return Math.max(1, Long.parseLong(value)); }
        catch (NumberFormatException ignored) { return 1; }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> object(Object value) {
        if (value == null) return Map.of();
        if (!(value instanceof Map<?, ?>)) throw new IllegalArgumentException("Expected JSON object");
        return (Map<String, Object>) value;
    }
}
