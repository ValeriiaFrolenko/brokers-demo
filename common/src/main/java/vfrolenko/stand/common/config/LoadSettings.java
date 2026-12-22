package vfrolenko.stand.common.config;

public record LoadSettings(Integer count, Integer payloadSize, Integer rate) {

    public LoadSettings {
        count = Required.value(count, "stand.load.count");
        payloadSize = Required.value(payloadSize, "stand.load.payload-size");
        rate = Required.value(rate, "stand.load.rate");
        if (count < 1) {
            throw new IllegalArgumentException("stand.load.count must be at least 1");
        }
        if (payloadSize < 0) {
            throw new IllegalArgumentException("stand.load.payload-size must not be negative");
        }
        if (rate < 0) {
            throw new IllegalArgumentException("stand.load.rate must not be negative (0 = unlimited)");
        }
    }
}
