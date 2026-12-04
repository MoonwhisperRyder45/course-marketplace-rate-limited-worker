package dev.learningmarket;

import dev.learningmarket.config.WorkerConfig;
import dev.learningmarket.infrai.InfraiQueueClient;
import dev.learningmarket.service.MarketplaceQueueWorker;

public final class MarketplaceWorkerApplication {
    public static void main(String[] args) {
        WorkerConfig config = WorkerConfig.fromEnvironment();
        try (MarketplaceQueueWorker worker = new MarketplaceQueueWorker(new InfraiQueueClient(config), config)) {
            int accepted = worker.runOnce();
            System.out.println("Completed " + accepted + " marketplace jobs.");
        }
    }
}
