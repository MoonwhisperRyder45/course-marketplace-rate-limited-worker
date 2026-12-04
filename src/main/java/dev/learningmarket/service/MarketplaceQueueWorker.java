package dev.learningmarket.service;

import dev.learningmarket.config.WorkerConfig;
import dev.learningmarket.domain.HandoffDecision;
import dev.learningmarket.domain.MarketplaceJob;
import dev.learningmarket.infrai.InfraiQueueClient;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutionException;

public final class MarketplaceQueueWorker implements AutoCloseable {
    private final InfraiQueueClient infrai;
    private final HandoffDecision decision;
    private final RequestRateLimiter rateLimiter;
    private final ExecutorService workers;

    public MarketplaceQueueWorker(InfraiQueueClient infrai, WorkerConfig config) {
        this.infrai = infrai;
        this.decision = new HandoffDecision();
        this.rateLimiter = new RequestRateLimiter(config.requestsPerSecond());
        this.workers = Executors.newFixedThreadPool(config.concurrency());
    }

    public int runOnce() {
        var messages = infrai.consume();
        var tasks = messages.stream().map(message -> workers.submit(() -> process(message))).toList();
        for (var task : tasks) {
            try {
                task.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for marketplace jobs", e);
            } catch (ExecutionException e) {
                throw new IllegalStateException("Marketplace job failed", e.getCause());
            }
        }
        return messages.size();
    }

    @SuppressWarnings("unchecked")
    private void process(Map<String, Object> message) {
        String messageId = String.valueOf(message.get("message_id"));
        Object rawPayload = message.get("payload");
        if (!(rawPayload instanceof Map<?, ?>)) throw new IllegalArgumentException("payload must be an object");
        MarketplaceJob job = MarketplaceJob.fromPayload((Map<String, Object>) rawPayload);
        decision.decide(job).ifPresent(handoff -> {
            rateLimiter.acquire();
            infrai.publish(handoff.payload(), "order-handoff-" + handoff.orderId());
        });
        infrai.ack(messageId);
    }

    @Override public void close() { workers.shutdown(); }
}
