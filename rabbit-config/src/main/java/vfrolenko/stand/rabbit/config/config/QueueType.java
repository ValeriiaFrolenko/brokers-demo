package vfrolenko.stand.rabbit.config.config;

import java.util.Locale;

public enum QueueType {
    CLASSIC, QUORUM;

    public String argument() {
        return name().toLowerCase(Locale.ROOT);
    }
}
