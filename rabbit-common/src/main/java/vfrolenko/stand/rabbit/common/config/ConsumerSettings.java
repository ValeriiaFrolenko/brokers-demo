package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record ConsumerSettings(
        @NotNull Boolean autoAck,
        @NotNull @Valid PrefetchSettings prefetch,
        @NotNull @Valid AckSettings ack) {

    @AssertTrue(message = "ack.batch-size must not exceed a non-zero prefetch.count")
    public boolean isAckBatchWithinPrefetch() {
        if (autoAck == null || prefetch == null || prefetch.count() == null || ack == null || ack.batchSize() == null) {
            return true;
        }
        return autoAck || prefetch.count() == 0 || ack.batchSize() <= prefetch.count();
    }
}
