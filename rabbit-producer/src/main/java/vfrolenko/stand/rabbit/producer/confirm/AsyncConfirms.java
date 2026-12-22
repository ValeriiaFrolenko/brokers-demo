package vfrolenko.stand.rabbit.producer.confirm;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.NavigableSet;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

final class AsyncConfirms implements ConfirmStrategy {

    private static final Logger log = LoggerFactory.getLogger(AsyncConfirms.class);

    private final Channel channel;
    private final int maxInFlight;
    private final Semaphore inFlight;
    // sequence numbers of published messages the broker has not settled yet
    private final NavigableSet<Long> outstanding = new ConcurrentSkipListSet<>();

    AsyncConfirms(Channel channel, int maxInFlight) {
        this.channel = channel;
        this.maxInFlight = maxInFlight;
        this.inFlight = new Semaphore(maxInFlight);
        channel.addConfirmListener(this::settle, (tag, multiple) -> {
            log.error("Broker rejected message(s): tag={}, multiple={}", tag, multiple);
            settle(tag, multiple);
        });
    }

    @Override
    public void beforePublish() throws InterruptedException {
        inFlight.acquire();
        outstanding.add(channel.getNextPublishSeqNo());
    }

    @Override
    public void flush() throws InterruptedException {
        if (!inFlight.tryAcquire(maxInFlight, TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
            throw new IllegalStateException("Timed out waiting for publisher confirms");
        }
        inFlight.release(maxInFlight);
    }

    private void settle(long tag, boolean multiple) {
        if (!multiple) {
            if (outstanding.remove(tag)) {
                inFlight.release();
            }
            return;
        }
        NavigableSet<Long> settled = outstanding.headSet(tag, true);
        int count = 0;
        while (settled.pollFirst() != null) {
            count++;
        }
        inFlight.release(count);
    }
}
