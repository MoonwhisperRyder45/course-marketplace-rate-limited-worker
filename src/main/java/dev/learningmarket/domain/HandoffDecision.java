package dev.learningmarket.domain;

import java.util.Optional;

public final class HandoffDecision {
    public Optional<OrderHandoff> decide(MarketplaceJob job) {
        if (!job.sellerAssetsReady() || !job.buyerUpdateAccepted()) return Optional.empty();
        return Optional.of(new OrderHandoff(job.orderId(), job.courseId(), "READY_FOR_LEARNER"));
    }
}
