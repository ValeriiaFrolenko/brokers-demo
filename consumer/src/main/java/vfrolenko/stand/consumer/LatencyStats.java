package vfrolenko.stand.consumer;

final class LatencyStats {

    private long count;
    private long totalMs;
    private long minMs = Long.MAX_VALUE;
    private long maxMs = Long.MIN_VALUE;

    synchronized void record(long latencyMs) {
        count++;
        totalMs += latencyMs;
        minMs = Math.min(minMs, latencyMs);
        maxMs = Math.max(maxMs, latencyMs);
    }

    synchronized String summary() {
        if (count == 0) {
            return "Consumed 0 messages";
        }
        return String.format("Consumed %d messages, latency ms: avg=%.1f min=%d max=%d",
                count, (double) totalMs / count, minMs, maxMs);
    }
}
