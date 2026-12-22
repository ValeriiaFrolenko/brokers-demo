package vfrolenko.stand.common.config;

import java.util.Locale;

public enum QueueType {
    CLASSIC, QUORUM;

    public String argument() {
        return name().toLowerCase(Locale.ROOT);
    }
}
