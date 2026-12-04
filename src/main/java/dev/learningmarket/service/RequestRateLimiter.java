package dev.learningmarket.service;

public final class RequestRateLimiter {
    private final long intervalNanos;
    private long nextPermit;

    public RequestRateLimiter(int requestsPerSecond) {
        this.intervalNanos = 1_000_000_000L / requestsPerSecond;
    }

    public synchronized void acquire() {
        long now = System.nanoTime();
        long wait = Math.max(0, nextPermit - now);
        if (wait > 0) {
            try { Thread.sleep(wait / 1_000_000L, (int) (wait % 1_000_000L)); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Interrupted", e); }
        }
        nextPermit = Math.max(now, nextPermit) + intervalNanos;
    }
}
