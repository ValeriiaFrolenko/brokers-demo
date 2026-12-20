package vfrolenko.orderservice;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConfirmCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.OrderCreatedEvent;
import vfrolenko.stand.common.StandProperties;
import vfrolenko.stand.common.StandProperties.ConfirmSettings;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.NavigableSet;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final Channel channel;
    private final JsonMapper jsonMapper;
    private final String exchange;
    private final String routingKey;
    private final boolean mandatory;
    private final AMQP.BasicProperties properties;
    private final ConfirmSettings confirms;

    // ASYNC mode: sequence numbers of published messages the broker has not settled yet
    private final NavigableSet<Long> outstanding = new ConcurrentSkipListSet<>();
    private final Semaphore inFlight;

    // BATCH mode: messages published since the last wait for confirms
    private int publishedSinceConfirm;

    public OrderEventPublisher(Channel channel, JsonMapper jsonMapper, StandProperties standProperties)
            throws IOException {
        var rabbit = standProperties.rabbitmq();
        this.channel = channel;
        this.jsonMapper = jsonMapper;
        this.exchange = rabbit.exchange().name();
        this.routingKey = rabbit.routingKey();
        this.mandatory = rabbit.publisher().mandatory();
        this.confirms = rabbit.publisher().confirms();
        this.inFlight = new Semaphore(confirms.maxInFlight());
        this.properties = new AMQP.BasicProperties.Builder()
                .contentType("application/json")
                .deliveryMode(rabbit.publisher().persistent() ? 2 : 1)
                .build();

        if (mandatory) {
            channel.addReturnListener(returned -> log.error("Message returned by the broker: code={}, text={}",
                    returned.getReplyCode(), returned.getReplyText()));
        }
        if (confirms.enabled()) {
            channel.confirmSelect();
            if (confirms.mode() == StandProperties.ConfirmMode.ASYNC) {
                ConfirmCallback onAck = (tag, multiple) -> settle(tag, multiple);
                ConfirmCallback onNack = (tag, multiple) -> {
                    log.error("Broker rejected message(s): tag={}, multiple={}", tag, multiple);
                    settle(tag, multiple);
                };
                channel.addConfirmListener(onAck, onNack);
            }
        }
    }

    public void publish(OrderCreatedEvent event) {
        byte[] body = jsonMapper.writeValueAsBytes(event);
        try {
            if (confirms.enabled() && confirms.mode() == StandProperties.ConfirmMode.ASYNC) {
                inFlight.acquire();
                outstanding.add(channel.getNextPublishSeqNo());
            }
            channel.basicPublish(exchange, routingKey, mandatory, properties, body);
            if (confirms.enabled()) {
                awaitConfirmsAfterPublish();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing", e);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for publisher confirms", e);
        }
    }

    /**
     * Waits for confirms of everything published so far. Needed for BATCH and ASYNC modes at the end of a run.
     */
    public void flush() {
        if (!confirms.enabled()) {
            return;
        }
        try {
            switch (confirms.mode()) {
                case PER_MESSAGE -> {
                }
                case BATCH -> {
                    if (publishedSinceConfirm > 0) {
                        channel.waitForConfirmsOrDie(confirms.timeoutMs());
                        publishedSinceConfirm = 0;
                    }
                }
                case ASYNC -> {
                    int permits = confirms.maxInFlight();
                    if (!inFlight.tryAcquire(permits, confirms.timeoutMs(), TimeUnit.MILLISECONDS)) {
                        throw new IllegalStateException("Timed out waiting for publisher confirms");
                    }
                    inFlight.release(permits);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for confirms", e);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for publisher confirms", e);
        }
    }

    private void awaitConfirmsAfterPublish() throws IOException, InterruptedException, TimeoutException {
        switch (confirms.mode()) {
            case PER_MESSAGE -> channel.waitForConfirmsOrDie(confirms.timeoutMs());
            case BATCH -> {
                publishedSinceConfirm++;
                if (publishedSinceConfirm >= confirms.batchSize()) {
                    channel.waitForConfirmsOrDie(confirms.timeoutMs());
                    publishedSinceConfirm = 0;
                }
            }
            case ASYNC -> {
            }
        }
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
