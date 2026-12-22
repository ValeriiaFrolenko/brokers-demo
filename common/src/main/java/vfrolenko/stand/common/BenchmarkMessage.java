package vfrolenko.stand.common;

import java.time.Instant;
import java.util.UUID;

public record BenchmarkMessage(UUID id, Instant createdAt, String payload) {
}
