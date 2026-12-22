package vfrolenko.stand.rabbit.producer.confirm;

import java.io.IOException;
import java.util.concurrent.TimeoutException;

/**
 * How the publisher waits for broker confirms. The default methods do nothing.
 */
public interface ConfirmStrategy {

    long TIMEOUT_MS = 5000;

    default void beforePublish() throws InterruptedException {
    }

    default void afterPublish() throws IOException, InterruptedException, TimeoutException {
    }

    default void flush() throws IOException, InterruptedException, TimeoutException {
    }
}
