package dev.learningmarket.config;

import java.net.URI;
import java.time.Duration;

public record WorkerConfig(
        URI baseUri,
        String apiKey,
        String queue,
        int maxMessages,
        int visibilityTimeout,
        int concurrency,
        int requestsPerSecond,
        Duration requestTimeout) {

    public static WorkerConfig fromEnvironment() {
        String key = required("INFRAI_API_KEY");
        return new WorkerConfig(
                URI.create("https://api.infrai.cc"),
                key,
                required("WORKER_QUEUE"),
                integer("WORKER_BATCH_SIZE", 8),
                integer("WORKER_VISIBILITY_SECONDS", 60),
                integer("WORKER_CONCURRENCY", 4),
                integer("WORKER_REQUESTS_PER_SECOND", 2),
                Duration.ofSeconds(integer("WORKER_HTTP_TIMEOUT_SECONDS", 30)));
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set");
        }
        return value;
    }

    private static int integer(String name, int fallback) {
        String value = System.getenv(name);
        int result = value == null ? fallback : Integer.parseInt(value);
        if (result < 1) throw new IllegalArgumentException(name + " must be positive");
        return result;
    }
}
