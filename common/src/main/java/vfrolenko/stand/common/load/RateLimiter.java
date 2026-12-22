package vfrolenko.stand.common.load;

import java.util.concurrent.TimeUnit;

/**
 * Spaces publications evenly from the start of the run. A rate of 0 disables the limit.
 */
public final class RateLimiter {

    private final int messagesPerSecond;
    private final long startNanos;

    public RateLimiter(int messagesPerSecond, long startNanos) {
        this.messagesPerSecond = messagesPerSecond;
        this.startNanos = startNanos;
    }

    public void awaitTurn(int alreadyPublished) {
        if (messagesPerSecond == 0) {
            return;
        }
        long dueNanos = startNanos + (long) (alreadyPublished * 1_000_000_000.0 / messagesPerSecond);
        long remainingNanos = dueNanos - System.nanoTime();
        if (remainingNanos <= 0) {
            return;
        }
        try {
            TimeUnit.NANOSECONDS.sleep(remainingNanos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while pacing publication", e);
        }
    }
}
