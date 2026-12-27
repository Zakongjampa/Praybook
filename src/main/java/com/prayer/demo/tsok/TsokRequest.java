package com.prayer.demo.tsok;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TsokRequest(
        @NotBlank @Size(max = 100) String name,
        TsokType type,
        @Size(max = 100) List<@NotNull @Positive Long> prayerIds,
        @Size(max = 100) List<@NotNull @Positive Long> bookIds) {
}
