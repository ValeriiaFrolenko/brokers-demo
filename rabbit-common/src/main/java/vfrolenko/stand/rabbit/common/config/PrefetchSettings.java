package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PrefetchSettings(@NotNull @Min(0) @Max(65535) Integer count) {
}
