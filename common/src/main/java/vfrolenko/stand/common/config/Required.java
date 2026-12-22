package vfrolenko.stand.common.config;

final class Required {

    private Required() {
    }

    static <T> T value(T value, String key) {
        if (value == null) {
            throw new IllegalStateException("Missing required configuration key: " + key);
        }
        return value;
    }
}
