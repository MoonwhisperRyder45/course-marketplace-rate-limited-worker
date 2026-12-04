package dev.learningmarket.domain;

public final class HandoffDecisionTest {
    public static void main(String[] args) {
        HandoffDecision decision = new HandoffDecision();
        var ready = new MarketplaceJob("order-204", "course-java-17", true, true);
        var waitingForBuyer = new MarketplaceJob("order-205", "course-java-17", true, false);

        OrderHandoff handoff = decision.decide(ready).orElseThrow();
        check(handoff.state().equals("READY_FOR_LEARNER"), "ready order should be handed off");
        check(decision.decide(waitingForBuyer).isEmpty(), "buyer acceptance gates the handoff");
        System.out.println("HandoffDecisionTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
